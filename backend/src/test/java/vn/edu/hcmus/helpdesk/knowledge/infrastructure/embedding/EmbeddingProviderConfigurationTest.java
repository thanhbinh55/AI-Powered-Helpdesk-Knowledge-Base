package vn.edu.hcmus.helpdesk.knowledge.infrastructure.embedding;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import vn.edu.hcmus.helpdesk.common.ai.DeterministicMockEmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;

import static org.assertj.core.api.Assertions.assertThat;

class EmbeddingProviderConfigurationTest {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(EmbeddingProviderConfiguration.class, CommonAiComponents.class);

    @Test
    void registersOneMockProviderWithoutCredentials() {
        context.withPropertyValues("AI_MODE=mock", "GEMINI_API_KEY=").run(result -> {
            assertThat(result).hasSingleBean(EmbeddingProvider.class);
            assertThat(result.getBean(EmbeddingProvider.class))
                    .isInstanceOf(MockEmbeddingProviderAdapter.class);
        });
    }

    @Test
    void registersOnlyLiveProviderWhenEnabled() {
        context.withPropertyValues("AI_MODE=live", "GEMINI_API_KEY=test-key").run(result -> {
            assertThat(result).hasSingleBean(EmbeddingProvider.class);
            assertThat(result.getBean(EmbeddingProvider.class))
                    .isInstanceOf(LiveEmbeddingProviderAdapter.class);
        });
    }

    @Test
    void rejectsLiveModeWithoutCredentials() {
        context.withPropertyValues("AI_MODE=live", "GEMINI_API_KEY=").run(result -> {
            assertThat(result).hasFailed();
            assertThat(result.getStartupFailure()).hasRootCauseMessage(
                    "GEMINI_API_KEY is required when AI_MODE=live");
        });
    }

    @Test
    void rejectsUnknownModeAndDimensionsIncompatibleWithPgvector() {
        context.withPropertyValues("AI_MODE=unknown").run(result -> {
            assertThat(result).hasFailed();
            assertThat(result.getStartupFailure()).hasRootCauseMessage("AI_MODE must be mock or live");
        });
        context.withPropertyValues("AI_MODE=mock", "app.ai.embedding-dimension=1536").run(result -> {
            assertThat(result).hasFailed();
            assertThat(result.getStartupFailure()).hasRootCauseMessage(
                    "app.ai.embedding-dimension must match pgvector(768)");
        });
    }

    @Configuration(proxyBeanMethods = false)
    @ComponentScan(basePackageClasses = DeterministicMockEmbeddingProvider.class)
    static class CommonAiComponents {
    }
}
