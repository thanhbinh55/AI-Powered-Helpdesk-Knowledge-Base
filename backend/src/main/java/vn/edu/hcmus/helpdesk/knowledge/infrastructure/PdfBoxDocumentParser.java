package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.knowledge.port.DocumentParserPort;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

/** Extracts text page by page and identifies image-only PDFs as a permanent failure. */
@Component
public class PdfBoxDocumentParser implements DocumentParserPort {
    public static final int MAX_PAGES = 200;

    @Override
    public List<ParsedPage> parse(InputStream stream, String mimeType) throws IOException {
        byte[] bytes = stream.readNBytes(KnowledgeFileValidator.MAX_BYTES + 1);
        if (bytes.length > KnowledgeFileValidator.MAX_BYTES) throw new KnowledgeIngestionException("FILE_TOO_LARGE", true);
        try (var document = Loader.loadPDF(bytes)) {
            if (document.isEncrypted()) throw new KnowledgeIngestionException("UNSUPPORTED_FILE_TYPE", true);
            if (document.getNumberOfPages() > MAX_PAGES) throw new KnowledgeIngestionException("DOCUMENT_LIMIT_EXCEEDED", true);
            List<ParsedPage> pages = new ArrayList<>();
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
                if (!content.isBlank()) pages.add(new ParsedPage(content, page));
            }
            if (pages.isEmpty()) throw new KnowledgeIngestionException("UNSUPPORTED_SCANNED_PDF", true);
            return pages;
        }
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
