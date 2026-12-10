package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.apache.pdfbox.Loader;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Validates bounded source content independently of the client-supplied MIME type. */
@Component
public class KnowledgeFileValidator {
    public static final int MAX_BYTES = 10 * 1024 * 1024;

    public record ValidatedFile(String filename, String mimeType, byte[] content) {}

    /** Reads at most 10 MiB plus one byte and checks the actual PDF or UTF-8 structure. */
    public ValidatedFile validate(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw invalid("Tệp không được để trống");
        if (file.getSize() > MAX_BYTES) throw tooLarge();
        byte[] bytes;
        try (var input = file.getInputStream()) {
            bytes = input.readNBytes(MAX_BYTES + 1);
        }
        if (bytes.length > MAX_BYTES) throw tooLarge();
        if (bytes.length == 0) throw invalid("Tệp không được để trống");
        String filename = file.getOriginalFilename();
        if (filename == null) throw invalid("Thiếu tên tệp");
        filename = filename.replace('\\', '/');
        filename = filename.substring(filename.lastIndexOf('/') + 1).replaceAll("[\\p{Cc}\\uFEFF]", "").trim();
        if (filename.isEmpty() || filename.length() > 255) throw invalid("Tên tệp không hợp lệ");
        String lower = filename.toLowerCase(Locale.ROOT);
        String mime;
        if (lower.endsWith(".pdf")) {
            if (!new String(bytes, 0, Math.min(bytes.length, 5), StandardCharsets.US_ASCII).equals("%PDF-")) {
                throw unsupported("Nội dung tệp PDF không hợp lệ");
            }
            try (var document = Loader.loadPDF(bytes)) {
                if (document.isEncrypted() || document.getNumberOfPages() == 0) {
                    throw unsupported("PDF mã hóa hoặc không có trang chưa được hỗ trợ");
                }
                if (document.getNumberOfPages() > PdfBoxDocumentParser.MAX_PAGES) {
                    throw invalid("Tệp PDF vượt quá giới hạn tối đa " + PdfBoxDocumentParser.MAX_PAGES + " trang");
                }
            } catch (IOException exception) {
                throw unsupported("Không đọc được cấu trúc PDF");
            }
            mime = "application/pdf";
        } else if (lower.endsWith(".txt") || lower.endsWith(".md")) {
            String text;
            try {
                text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            } catch (CharacterCodingException exception) {
                throw unsupported("Tệp văn bản phải dùng UTF-8");
            }
            if (text.codePoints().anyMatch(value -> Character.isISOControl(value)
                    && value != '\t' && value != '\r' && value != '\n' && value != '\f')) {
                throw unsupported("Tệp chứa dữ liệu nhị phân");
            }
            mime = lower.endsWith(".md") ? "text/markdown" : "text/plain";
        } else {
            throw unsupported("Chỉ hỗ trợ PDF, TXT và Markdown");
        }
        return new ValidatedFile(filename, mime, bytes);
    }

    private static AppException invalid(String message) {
        return AppException.badRequest(ErrorCode.VALIDATION_FAILED, message);
    }

    private static AppException unsupported(String message) {
        return new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE, message, HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    private static AppException tooLarge() {
        return new AppException(ErrorCode.FILE_TOO_LARGE, "Tệp vượt quá 10 MiB", HttpStatus.PAYLOAD_TOO_LARGE);
    }
}
