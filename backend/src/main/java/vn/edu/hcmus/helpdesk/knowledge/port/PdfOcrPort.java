package vn.edu.hcmus.helpdesk.knowledge.port;

import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionException;

import java.util.Optional;

/** Extracts text from rendered scanned PDF page images when no native text layer exists. */
public interface PdfOcrPort {
    /**
     * Extracts plain text from a single rendered PNG page image.
     *
     * @param pngBytes rendered PNG image bytes for the page
     * @param pageNumber 1-based page number for context
     * @return extracted text if readable characters were found, otherwise empty
     * @throws InterruptedException if the worker thread is cancelled during OCR
     */
    Optional<String> extractText(byte[] pngBytes, int pageNumber) throws InterruptedException;

    /** Indicates whether OCR fallback is active for scanned PDFs. */
    default boolean isEnabled() {
        return true;
    }

    /** Returns a disabled OCR port that preserves legacy rejection of scanned PDFs. */
    static PdfOcrPort disabled() {
        return new PdfOcrPort() {
            @Override
            public Optional<String> extractText(byte[] pngBytes, int pageNumber) {
                throw new KnowledgeIngestionException("UNSUPPORTED_SCANNED_PDF", true);
            }

            @Override
            public boolean isEnabled() {
                return false;
            }
        };
    }
}
