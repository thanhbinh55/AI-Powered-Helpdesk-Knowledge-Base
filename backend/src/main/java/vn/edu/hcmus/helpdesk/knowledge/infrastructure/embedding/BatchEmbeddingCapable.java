package vn.edu.hcmus.helpdesk.knowledge.infrastructure.embedding;

import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

import java.util.List;

/**
 * Internal batch-embedding capability for live adapters without altering the public {@code EmbeddingProvider} port.
 */
public interface BatchEmbeddingCapable {
    List<EmbeddingResult> embedBatch(List<String> texts) throws InterruptedException;
}
