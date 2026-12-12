package vn.edu.hcmus.helpdesk.knowledge.infrastructure.ocr;

import vn.edu.hcmus.helpdesk.knowledge.port.PdfOcrPort;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;

/** Deterministic offline OCR adapter for mock mode and CI integration tests. */
public final class MockPdfOcrAdapter implements PdfOcrPort {
    private static final int MIN_INK_TRANSITIONS = 12;

    @Override
    public Optional<String> extractText(byte[] pngBytes, int pageNumber) throws InterruptedException {
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
        }
        if (pngBytes == null || pngBytes.length == 0) {
            return Optional.empty();
        }
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(pngBytes));
        } catch (IOException exception) {
            return Optional.empty();
        }
        if (image == null) {
            return Optional.empty();
        }
        try {
            if (!hasTextLikeInkTransitions(image)) {
                return Optional.empty();
            }
            return Optional.of("Nội dung trích xuất OCR trang " + pageNumber
                    + ": Chính sách bảo hành sản phẩm điện tử Clarune áp dụng trong 24 tháng.");
        } finally {
            image.flush();
        }
    }

    /** Distinguishes multi-stroke text images from blank pages or solid color blocks. */
    private static boolean hasTextLikeInkTransitions(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int stepY = Math.max(1, height / 80);
        int stepX = Math.max(1, width / 300);
        int textRows = 0;
        for (int y = 0; y < height; y += stepY) {
            boolean prevDark = false;
            int rowTransitions = 0;
            for (int x = 0; x < width; x += stepX) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int luma = (r * 299 + g * 587 + b * 114) / 1000;
                boolean dark = luma < 200;
                if (x > 0 && dark != prevDark) {
                    rowTransitions++;
                }
                prevDark = dark;
            }
            if (rowTransitions >= 8) {
                textRows++;
                if (textRows >= 2) {
                    return true;
                }
            }
        }
        return false;
    }
}
