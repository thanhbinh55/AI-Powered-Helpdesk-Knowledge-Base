package vn.edu.hcmus.helpdesk.knowledge.infrastructure.embedding;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;

import java.net.http.HttpClient;
import java.time.Duration;

/** Selects a single embedding adapter for the lifetime of the application. */
@Configuration(proxyBeanMethods = false)
class EmbeddingProviderConfiguration {
    @Bean
    EmbeddingProvider embeddingProvider(
            @Value("${app.ai.mode:mock}") String mode,
            @Value("${app.ai.embedding-dimension:768}") int dimension,
            @Value("${app.ai.embedding-model:gemini-embedding-2}") String model,
            @Value("${app.ai.gemini-api-key:}") String apiKey) {
        if (dimension != EmbeddingProvider.DIMENSION) {
            throw new IllegalArgumentException("app.ai.embedding-dimension must match pgvector(768)");
        }
        return switch (mode) {
            case "mock" -> new MockEmbeddingProviderAdapter();
            case "live" -> new LiveEmbeddingProviderAdapter(geminiClient(), model, apiKey);
            default -> throw new IllegalArgumentException("AI_MODE must be mock or live");
        };
    }

    /** Configures interruptible, bounded HTTP connections to the Gemini Developer API. */
    private RestClient geminiClient() {
        var httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .requestFactory(factory)
                .build();
    }
}
