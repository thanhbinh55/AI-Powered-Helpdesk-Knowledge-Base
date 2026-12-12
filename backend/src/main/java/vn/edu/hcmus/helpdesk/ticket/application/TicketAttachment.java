package vn.edu.hcmus.helpdesk.ticket.application;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.apache.pdfbox.Loader;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

record TicketAttachment(String filename, byte[] content) {
    private static final int MAX_BYTES = 10 * 1024 * 1024;

    static TicketAttachment read(MultipartFile file) {
        if (file.isEmpty()) throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Tệp đính kèm trống.");
        if (file.getSize() > MAX_BYTES) {
            throw new AppException(ErrorCode.FILE_TOO_LARGE, "Tệp đính kèm vượt quá 10 MiB.", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String name = file.getOriginalFilename();
        if (name == null) throw unsupported();
        name = name.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cc}\\p{Cf}<>:\"|?*]", "_").strip();
        int dot = name.lastIndexOf('.');
        if (dot < 1 || name.length() > 255 || name.startsWith(".")) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Tên tệp đính kèm không hợp lệ.");
        }
        try {
            byte[] bytes = file.getBytes();
            switch (name.substring(dot + 1).toLowerCase(Locale.ROOT)) {
                case "pdf" -> {
                    if (bytes.length < 5 || !new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) {
                        throw unsupported();
                    }
                    try (var pdf = Loader.loadPDF(bytes)) {
                        if (pdf.isEncrypted() || pdf.getNumberOfPages() == 0) throw unsupported();
                    }
                }
                case "jpg", "jpeg" -> checkImage(bytes, "JPEG");
                case "png" -> checkImage(bytes, "PNG");
                default -> throw unsupported();
            }
            return new TicketAttachment(name, bytes);
        } catch (IOException ex) {
            throw unsupported();
        }
    }

    private static void checkImage(byte[] bytes, String format) throws IOException {
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw unsupported();
            var reader = readers.next();
            try {
                if (!format.equalsIgnoreCase(reader.getFormatName())) throw unsupported();
                reader.setInput(input, true, true);
                // Validate the image header without allocating a full-size bitmap.
                if (reader.getWidth(0) <= 0 || reader.getHeight(0) <= 0) throw unsupported();
            } finally {
                reader.dispose();
            }
        }
    }

    private static AppException unsupported() {
        return new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE,
                "Hãy chọn ảnh PNG, JPEG hoặc tệp PDF hợp lệ, không đặt mật khẩu.", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }
}
