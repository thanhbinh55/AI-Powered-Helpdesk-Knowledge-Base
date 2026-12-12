package vn.edu.hcmus.helpdesk.knowledge.infrastructure.ocr;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Builds deterministic scanned (image-only) and native-text PDF fixtures for OCR tests. */
public final class OcrTestPdfSamples {
    private OcrTestPdfSamples() {}

    /** Renders each page's text lines into an image and embeds it into a PDF with zero text layer. */
    public static byte[] readableScannedPdf(String... pageLines) throws IOException {
        try (var pdf = new PDDocument(); var out = new ByteArrayOutputStream()) {
            for (String line : pageLines) {
                var page = new PDPage();
                pdf.addPage(page);
                BufferedImage img = renderTextImage(line);
                var pdImage = LosslessFactory.createFromImage(pdf, img);
                img.flush();
                try (var content = new PDPageContentStream(pdf, page)) {
                    content.drawImage(pdImage, 36, 540, 540, 180);
                }
            }
            pdf.save(out);
            return out.toByteArray();
        }
    }

    /** Creates an image-only PDF containing blank white pages with no readable strokes. */
    public static byte[] blankScannedPdf(int pageCount) throws IOException {
        try (var pdf = new PDDocument(); var out = new ByteArrayOutputStream()) {
            for (int i = 0; i < pageCount; i++) {
                var page = new PDPage();
                pdf.addPage(page);
                BufferedImage img = new BufferedImage(200, 80, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = img.createGraphics();
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, 200, 80);
                g.dispose();
                var pdImage = LosslessFactory.createFromImage(pdf, img);
                img.flush();
                try (var content = new PDPageContentStream(pdf, page)) {
                    content.drawImage(pdImage, 36, 620, 200, 80);
                }
            }
            pdf.save(out);
            return out.toByteArray();
        }
    }

    /** Creates a standard PDF with a native text layer. */
    public static byte[] nativeTextPdf(String text) throws IOException {
        try (var pdf = new PDDocument(); var out = new ByteArrayOutputStream()) {
            var page = new PDPage();
            pdf.addPage(page);
            try (var content = new PDPageContentStream(pdf, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(40, 700);
                content.showText(text);
                content.endText();
            }
            pdf.save(out);
            return out.toByteArray();
        }
    }

    private static BufferedImage renderTextImage(String text) {
        BufferedImage image = new BufferedImage(1200, 400, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 1200, 400);
        g.setColor(Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        String[] lines = text.split("\\n");
        int y = 90;
        for (String line : lines) {
            g.drawString(line, 40, y);
            y += 55;
        }
        g.dispose();
        return image;
    }
}
