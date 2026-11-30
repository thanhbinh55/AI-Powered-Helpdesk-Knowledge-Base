package vn.edu.hcmus.helpdesk.knowledge.port;

/**
 * Immutable result of an embedding request (DEC-06: 768-dimensional vector).
 */
public record EmbeddingResult(
        String model,
        int dimension,
        float[] vector
) {
}
