package vn.edu.hcmus.helpdesk.knowledge.infrastructure.ocr;

import org.junit.jupiter.api.Test;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionException;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OcrProviderConfigurationTest {
    private final OcrProviderConfiguration config = new OcrProviderConfiguration();

    @Test
    void selectsAdapterBasedOnModeAndAiMode() {
        var mockPort = config.pdfOcrPort("auto", "mock", "gemini-3.5-flash-lite", "", Duration.ofSeconds(15));
        assertThat(mockPort).isInstanceOf(MockPdfOcrAdapter.class);
        assertThat(mockPort.isEnabled()).isTrue();

        var livePort = config.pdfOcrPort("auto", "live", "gemini-3.5-flash-lite", "api-key", Duration.ofSeconds(15));
        assertThat(livePort).isInstanceOf(GeminiVisionOcrAdapter.class);

        var disabledPort = config.pdfOcrPort("disabled", "live", "gemini-3.5-flash-lite", "api-key", Duration.ofSeconds(15));
        assertThat(disabledPort.isEnabled()).isFalse();
        assertThatThrownBy(() -> disabledPort.extractText(new byte[]{1}, 1))
                .isInstanceOfSatisfying(KnowledgeIngestionException.class, ex -> {
                    assertThat(ex.code()).isEqualTo("UNSUPPORTED_SCANNED_PDF");
                    assertThat(ex.permanent()).isTrue();
                });

        assertThatThrownBy(() -> config.pdfOcrPort("unknown", "mock", "gemini-3.5-flash-lite", "", Duration.ofSeconds(15)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
