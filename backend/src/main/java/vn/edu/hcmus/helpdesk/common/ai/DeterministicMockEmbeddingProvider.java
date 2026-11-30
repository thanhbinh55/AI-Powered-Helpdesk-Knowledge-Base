package vn.edu.hcmus.helpdesk.common.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Deterministic 768-dimension fallback {@link EmbeddingProvider} active when no live/module-specific
 * EmbeddingProvider bean is registered yet (or when running offline/CI tests).
 *
 * Guarantees normalized unit-length 768-d vectors compatible with PostgreSQL pgvector {@code vector(768)}
 * and cosine similarity queries ({@code 1 - (embedding <=> query_vec)}).
 */
@Component
@ConditionalOnMissingBean(value = EmbeddingProvider.class, ignored = DeterministicMockEmbeddingProvider.class)
public class DeterministicMockEmbeddingProvider implements EmbeddingProvider {

    public static final int DIMENSION = 768;
    public static final String MODEL_NAME = "mock-gemini-embedding-2-768d";

    @Override
    public EmbeddingResult embed(String text) {
        String normalized = (text == null) ? "" : text.trim().toLowerCase();
        float[] vector = new float[DIMENSION];
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] seed = sha256.digest(normalized.getBytes(StandardCharsets.UTF_8));
            double sumSquares = 0.0;
            for (int i = 0; i < DIMENSION; i++) {
                if (i > 0 && i % 32 == 0) {
                    sha256.update(seed);
                    sha256.update((byte) (i / 32));
                    seed = sha256.digest();
                }
                int b = seed[i % 32];
                float val = b / 128.0f;
                vector[i] = val;
                sumSquares += (double) val * val;
            }
            double norm = Math.sqrt(sumSquares);
            if (norm > 1e-9) {
                for (int i = 0; i < DIMENSION; i++) {
                    vector[i] = (float) (vector[i] / norm);
                }
            } else {
                vector[0] = 1.0f;
            }
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
        return new EmbeddingResult(MODEL_NAME, DIMENSION, vector);
    }
}
