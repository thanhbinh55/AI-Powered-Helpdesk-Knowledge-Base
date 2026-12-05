package vn.edu.hcmus.helpdesk.knowledge.infrastructure.embedding;

import org.junit.jupiter.api.Test;
import vn.edu.hcmus.helpdesk.common.ai.DeterministicMockEmbeddingProvider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class MockEmbeddingProviderAdapterTest {
    private final MockEmbeddingProviderAdapter adapter = new MockEmbeddingProviderAdapter();

    @Test
    void producesStableNormalized768DimensionalVectors() {
        var result = adapter.embed("TV không lên nguồn");
        assertThat(result.model()).isEqualTo(DeterministicMockEmbeddingProvider.MODEL_NAME);
        assertThat(result.dimension()).isEqualTo(768);
        assertThat(result.vector()).hasSize(768);
        assertThat(result.vector()).containsExactly(adapter.embed("  tv không lên nguồn  ").vector());
        assertThat(result.vector()).isNotEqualTo(adapter.embed("Máy giặt không xả nước").vector());

        double squaredNorm = 0;
        for (float component : result.vector()) {
            assertThat(component).isFinite();
            squaredNorm += (double) component * component;
        }
        assertThat(squaredNorm).isCloseTo(1.0, within(1e-6));
    }
}
