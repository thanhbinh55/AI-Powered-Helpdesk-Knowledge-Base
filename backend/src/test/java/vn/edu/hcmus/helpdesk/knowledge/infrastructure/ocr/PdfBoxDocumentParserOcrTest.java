package vn.edu.hcmus.helpdesk.knowledge.infrastructure.ocr;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionException;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.PdfBoxDocumentParser;
import vn.edu.hcmus.helpdesk.knowledge.port.PdfOcrPort;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PdfBoxDocumentParserOcrTest {
    @Test
    void nativeTextPdfBypassesOcr() throws Exception {
        PdfOcrPort ocr = mock(PdfOcrPort.class);
        var parser = new PdfBoxDocumentParser(ocr, 20, 150f);
        byte[] nativePdf = OcrTestPdfSamples.nativeTextPdf("Native warranty policy text");

        var pages = parser.parse(new ByteArrayInputStream(nativePdf), "application/pdf");
        assertThat(pages).singleElement().satisfies(p -> {
            assertThat(p.pageNumber()).isEqualTo(1);
            assertThat(p.content()).contains("Native warranty policy text");
        });
        verifyNoInteractions(ocr);
    }

    @Test
    void readableScannedPdfExtractsTextViaOcrWithPageNumbers() throws Exception {
        PdfOcrPort ocr = mock(PdfOcrPort.class);
        when(ocr.isEnabled()).thenReturn(true);
        when(ocr.extractText(any(), eq(1))).thenReturn(Optional.of("Trang 1: Bảo hành Tivi 24 tháng"));
        when(ocr.extractText(any(), eq(2))).thenReturn(Optional.of("Trang 2: Đổi trả trong 7 ngày"));

        var parser = new PdfBoxDocumentParser(ocr, 20, 150f);
        byte[] scanPdf = OcrTestPdfSamples.readableScannedPdf("Page 1", "Page 2");

        var pages = parser.parse(new ByteArrayInputStream(scanPdf), "application/pdf");
        assertThat(pages).hasSize(2);
        assertThat(pages.get(0).pageNumber()).isEqualTo(1);
        assertThat(pages.get(0).content()).isEqualTo("Trang 1: Bảo hành Tivi 24 tháng");
        assertThat(pages.get(1).pageNumber()).isEqualTo(2);
        assertThat(pages.get(1).content()).isEqualTo("Trang 2: Đổi trả trong 7 ngày");
        verify(ocr).extractText(any(), eq(1));
        verify(ocr).extractText(any(), eq(2));
    }

    @Test
    void mixedPdfUsesOcrForScannedPagesAndKeepsTheirOriginalPageNumbers() throws Exception {
        PdfOcrPort ocr = mock(PdfOcrPort.class);
        when(ocr.isEnabled()).thenReturn(true);
        when(ocr.extractText(any(), eq(1))).thenReturn(Optional.of("Bảo hành TV 24 tháng"));

        byte[] source;
        try (var mixed = new PDDocument(); var out = new ByteArrayOutputStream();
             var scan = Loader.loadPDF(OcrTestPdfSamples.readableScannedPdf("Scanned warranty policy"));
             var nativeText = Loader.loadPDF(OcrTestPdfSamples.nativeTextPdf("Native text"))) {
            var merger = new PDFMergerUtility();
            merger.appendDocument(mixed, scan);
            mixed.addPage(new PDPage());
            merger.appendDocument(mixed, nativeText);
            mixed.save(out);
            source = out.toByteArray();
        }

        var parser = new PdfBoxDocumentParser(ocr, 1, 150f);
        var pages = parser.parse(new ByteArrayInputStream(source), "application/pdf");

        assertThat(pages).extracting(page -> page.pageNumber()).containsExactly(1, 3);
        assertThat(pages).extracting(page -> page.content()).containsExactly("Bảo hành TV 24 tháng", "Native text");
        verify(ocr).extractText(any(), anyInt());
    }

    @Test
    void blankScannedPdfThrowsPermanentOcrNoText() throws Exception {
        var parser = new PdfBoxDocumentParser(new MockPdfOcrAdapter(), 20, 150f);
        byte[] blankPdf = OcrTestPdfSamples.blankScannedPdf(1);

        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(blankPdf), "application/pdf"))
                .isInstanceOfSatisfying(KnowledgeIngestionException.class, ex -> {
                    assertThat(ex.code()).isEqualTo("OCR_NO_TEXT");
                    assertThat(ex.permanent()).isTrue();
                });
    }

    @Test
    void scannedPdfExceedingOcrPageLimitFailsWithoutCallingOcr() throws Exception {
        PdfOcrPort ocr = mock(PdfOcrPort.class);
        when(ocr.isEnabled()).thenReturn(true);
        var parser = new PdfBoxDocumentParser(ocr, 20, 150f);
        byte[] pdf21 = OcrTestPdfSamples.blankScannedPdf(21);

        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(pdf21), "application/pdf"))
                .isInstanceOfSatisfying(KnowledgeIngestionException.class, ex -> {
                    assertThat(ex.code()).isEqualTo("OCR_PAGE_LIMIT_EXCEEDED");
                    assertThat(ex.permanent()).isTrue();
                });
        verify(ocr).isEnabled();
        verify(ocr, org.mockito.Mockito.never()).extractText(any(), anyInt());
    }

    @Test
    void disabledOcrPreservesUnsupportedScannedPdfCode() throws Exception {
        var parser = new PdfBoxDocumentParser(PdfOcrPort.disabled(), 20, 150f);
        byte[] scanPdf = OcrTestPdfSamples.readableScannedPdf("Test");

        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(scanPdf), "application/pdf"))
                .isInstanceOfSatisfying(KnowledgeIngestionException.class, ex -> {
                    assertThat(ex.code()).isEqualTo("UNSUPPORTED_SCANNED_PDF");
                    assertThat(ex.permanent()).isTrue();
                });
    }
}
