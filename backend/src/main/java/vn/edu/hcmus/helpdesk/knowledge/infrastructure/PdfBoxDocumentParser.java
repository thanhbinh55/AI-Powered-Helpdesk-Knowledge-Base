package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.knowledge.port.DocumentParserPort;
import vn.edu.hcmus.helpdesk.knowledge.port.PdfOcrPort;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Extracts text page by page and falls back to bounded OCR for pages without a text layer. */
@Component
public class PdfBoxDocumentParser implements DocumentParserPort {
    public static final int MAX_PAGES = 200;
    public static final int DEFAULT_MAX_OCR_PAGES = 20;
    public static final float DEFAULT_OCR_DPI = 150f;

    private final PdfOcrPort ocrPort;
    private final int maxOcrPages;
    private final float ocrDpi;

    public PdfBoxDocumentParser() {
        this(PdfOcrPort.disabled(), DEFAULT_MAX_OCR_PAGES, DEFAULT_OCR_DPI);
    }

    @Autowired
    public PdfBoxDocumentParser(
            PdfOcrPort ocrPort,
            @Value("${app.knowledge.ocr.max-pages:20}") int maxOcrPages,
            @Value("${app.knowledge.ocr.dpi:150}") float ocrDpi) {
        if (maxOcrPages <= 0 || maxOcrPages > MAX_PAGES) {
            throw new IllegalArgumentException("app.knowledge.ocr.max-pages must be between 1 and " + MAX_PAGES);
        }
        if (ocrDpi < 72f || ocrDpi > 300f) {
            throw new IllegalArgumentException("app.knowledge.ocr.dpi must be between 72 and 300");
        }
        this.ocrPort = ocrPort;
        this.maxOcrPages = maxOcrPages;
        this.ocrDpi = ocrDpi;
    }

    @Override
    public List<ParsedPage> parse(InputStream stream, String mimeType) throws IOException {
        byte[] bytes = stream.readNBytes(KnowledgeFileValidator.MAX_BYTES + 1);
        if (bytes.length > KnowledgeFileValidator.MAX_BYTES) throw new KnowledgeIngestionException("FILE_TOO_LARGE", true);
        try (var document = Loader.loadPDF(bytes)) {
            if (document.isEncrypted()) throw new KnowledgeIngestionException("UNSUPPORTED_FILE_TYPE", true);
            if (document.getNumberOfPages() > MAX_PAGES) throw new KnowledgeIngestionException("DOCUMENT_LIMIT_EXCEEDED", true);
            List<ParsedPage> pages = new ArrayList<>();
            List<Integer> scanPages = new ArrayList<>();
            var stripper = new PDFTextStripper();
            int remaining = MAX_TEXT_CHARACTERS;
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                var text = new BoundedWriter(remaining);
                stripper.writeText(document, text);
                String content = text.toString().strip();
                remaining -= content.length();
                if (!content.isBlank()) {
                    pages.add(new ParsedPage(content, page));
                } else if (document.getPage(page - 1).hasContents()) {
                    scanPages.add(page);
                }
            }
            if (!pages.isEmpty() && scanPages.isEmpty()) return pages;
            if (!ocrPort.isEnabled()) {
                if (!pages.isEmpty()) return pages;
                throw new KnowledgeIngestionException("UNSUPPORTED_SCANNED_PDF", true);
            }
            if (scanPages.size() > maxOcrPages) {
                throw new KnowledgeIngestionException("OCR_PAGE_LIMIT_EXCEEDED", true);
            }
            pages.addAll(parseWithOcr(document, scanPages, remaining));
            if (pages.isEmpty()) throw new KnowledgeIngestionException("OCR_NO_TEXT", true);
            pages.sort(Comparator.comparingInt(ParsedPage::pageNumber));
            return pages;
        }
    }

    private List<ParsedPage> parseWithOcr(PDDocument document, List<Integer> scanPages, int remaining)
            throws IOException {
        List<ParsedPage> ocrPages = new ArrayList<>();
        var renderer = new PDFRenderer(document);
        for (int page : scanPages) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            BufferedImage image = renderer.renderImageWithDPI(page - 1, ocrDpi, ImageType.RGB);
            byte[] pngBytes;
            try {
                var pngOut = new ByteArrayOutputStream();
                ImageIO.write(image, "png", pngOut);
                pngBytes = pngOut.toByteArray();
            } finally {
                image.flush();
            }
            String extracted;
            try {
                extracted = ocrPort.extractText(pngBytes, page).orElse("").strip();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new InterruptedIOException();
            }
            if (!extracted.isBlank()) {
                if (extracted.length() > remaining) {
                    throw new KnowledgeIngestionException("DOCUMENT_LIMIT_EXCEEDED", true);
                }
                remaining -= extracted.length();
                ocrPages.add(new ParsedPage(extracted, page));
            }
        }
        return ocrPages;
    }

    /** Bounds extracted text even when a small PDF expands into a large content stream. */
    private static class BoundedWriter extends Writer {
        private final StringBuilder text = new StringBuilder();
        private final int limit;
        BoundedWriter(int limit) { this.limit = limit; }
        @Override public void write(char[] chars, int offset, int count) {
            if (count > limit - text.length()) throw new KnowledgeIngestionException("DOCUMENT_LIMIT_EXCEEDED", true);
            text.append(chars, offset, count);
        }
        @Override public void flush() {}
        @Override public void close() {}
        @Override public String toString() { return text.toString(); }
    }
}
