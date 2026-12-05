package vn.edu.hcmus.helpdesk.knowledge.infrastructure.embedding;

import vn.edu.hcmus.helpdesk.common.ai.DeterministicMockEmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

/** Implements the Knowledge embedding port for offline development and tests. */
public final class MockEmbeddingProviderAdapter implements EmbeddingProvider {
    private final DeterministicMockEmbeddingProvider provider = new DeterministicMockEmbeddingProvider();

    @Override
    public EmbeddingResult embed(String text) {
        return provider.embed(text);
    }
}
