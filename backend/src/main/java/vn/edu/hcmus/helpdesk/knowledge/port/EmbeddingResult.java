package vn.edu.hcmus.helpdesk.knowledge.port;

/**
 * Immutable result of an embedding request (DEC-06: 768-dimensional vector).
 */
public record EmbeddingResult(
        String model,
        int dimension,
        float[] vector
) {
    /** Validates provider output before storage or cosine search. */
    public boolean isValid() {
        if (dimension != EmbeddingProvider.DIMENSION || vector == null || vector.length != dimension
                || model == null || model.isBlank()) return false;
        boolean nonzero = false;
        for (float component : vector) {
            if (!Float.isFinite(component)) return false;
            nonzero |= component != 0;
        }
        return nonzero;
    }
}
