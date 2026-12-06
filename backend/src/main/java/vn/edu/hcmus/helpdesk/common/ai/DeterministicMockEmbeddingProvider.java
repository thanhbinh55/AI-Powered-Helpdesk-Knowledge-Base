package vn.edu.hcmus.helpdesk.common.ai;

import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * Generates deterministic unit-length embeddings for the Knowledge mock adapter.
 */
public class DeterministicMockEmbeddingProvider implements EmbeddingProvider {

    public static final int DIMENSION = EmbeddingProvider.DIMENSION;
    public static final String MODEL_NAME = "mock-gemini-embedding-2-768d";

    @Override
    public EmbeddingResult embed(String text) {
        String normalized = (text == null) ? "" : text.trim().toLowerCase(Locale.ROOT);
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
