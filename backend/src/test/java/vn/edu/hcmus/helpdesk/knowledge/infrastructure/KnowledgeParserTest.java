package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import vn.edu.hcmus.helpdesk.knowledge.port.DocumentParserPort.ParsedPage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class KnowledgeParserTest {
    @Test
    void markdownPreservesHeadingsAndUnicodeSafeOverlappingSections() throws Exception {
        String text = "# TV\n" + "😀 nguồn điện ".repeat(500) + "\n## HDMI\nKiểm tra âm thanh";
        var pages = new PlainTextMarkdownParser().parse(
                new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), "text/markdown");
        assertThat(pages).hasSize(2);
        var chunks = new KnowledgeChunker().split(pages);
        assertThat(chunks.size()).isGreaterThan(2);
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk.pageNumber()).isNull();
            assertThat(chunk.content().codePointCount(0, chunk.content().length())).isLessThanOrEqualTo(2100);
            assertThat(Character.isLowSurrogate(chunk.content().charAt(0))).isFalse();
            assertThat(Character.isHighSurrogate(chunk.content().charAt(chunk.content().length() - 1))).isFalse();
        });
        assertThat(chunks.getLast().content()).startsWith("## HDMI");
        assertThatThrownBy(() -> new KnowledgeChunker().split(List.of(new ParsedPage("x".repeat(500_000), null))))
                .isInstanceOfSatisfying(KnowledgeIngestionException.class,
                        error -> assertThat(error.code()).isEqualTo("DOCUMENT_LIMIT_EXCEEDED"));
    }

    @Test
    void pdfKeepsPageNumbersAndRejectsImageOnlyOrExcessivePages() throws Exception {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.addPage(new PDPage());
            try (var content = new PDPageContentStream(document, document.getPage(1))) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(20, 100);
                content.showText("TV warranty");
                content.endText();
            }
            document.save(output);
            var pages = new PdfBoxDocumentParser().parse(new ByteArrayInputStream(output.toByteArray()), "application/pdf");
            assertThat(pages).singleElement().satisfies(page -> {
                assertThat(page.pageNumber()).isEqualTo(2);
                assertThat(page.content()).contains("TV warranty");
            });
        }
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.save(output);
            assertThatThrownBy(() -> new PdfBoxDocumentParser().parse(new ByteArrayInputStream(output.toByteArray()), "application/pdf"))
                    .isInstanceOfSatisfying(KnowledgeIngestionException.class,
                            error -> assertThat(error.code()).isEqualTo("UNSUPPORTED_SCANNED_PDF"));
            for (int i = 1; i <= PdfBoxDocumentParser.MAX_PAGES; i++) document.addPage(new PDPage());
            output.reset();
            document.save(output);
            assertThatThrownBy(() -> new PdfBoxDocumentParser().parse(new ByteArrayInputStream(output.toByteArray()), "application/pdf"))
                    .isInstanceOfSatisfying(KnowledgeIngestionException.class,
                            error -> assertThat(error.code()).isEqualTo("DOCUMENT_LIMIT_EXCEEDED"));
        }
    }
}
