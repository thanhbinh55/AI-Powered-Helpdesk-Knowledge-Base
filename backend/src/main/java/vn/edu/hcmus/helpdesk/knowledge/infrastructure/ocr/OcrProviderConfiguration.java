package vn.edu.hcmus.helpdesk.knowledge.infrastructure.ocr;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import vn.edu.hcmus.helpdesk.knowledge.port.PdfOcrPort;

import java.net.http.HttpClient;
import java.time.Duration;

/** Selects the OCR adapter for scanned PDF fallback based on configuration. */
@Configuration(proxyBeanMethods = false)
class OcrProviderConfiguration {
    @Bean
    PdfOcrPort pdfOcrPort(
            @Value("${app.knowledge.ocr.mode:auto}") String ocrMode,
            @Value("${app.ai.mode:mock}") String aiMode,
            @Value("${app.knowledge.ocr.model:${app.ai.llm-model:gemini-3.5-flash-lite}}") String model,
            @Value("${app.ai.gemini-api-key:}") String apiKey,
            @Value("${app.knowledge.ocr.read-timeout:PT15S}") Duration readTimeout) {
        String effectiveMode = "auto".equals(ocrMode)
                ? ("live".equals(aiMode) ? "gemini" : "mock")
                : ocrMode;
        return switch (effectiveMode) {
            case "mock" -> new MockPdfOcrAdapter();
            case "gemini" -> new GeminiVisionOcrAdapter(geminiClient(readTimeout), model, apiKey);
            case "disabled" -> PdfOcrPort.disabled();
            default -> throw new IllegalArgumentException(
                    "KNOWLEDGE_OCR_MODE must be auto, gemini, mock, or disabled");
        };
    }

    private RestClient geminiClient(Duration readTimeout) {
        var httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(readTimeout);
        return RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .requestFactory(factory)
                .build();
    }
}
