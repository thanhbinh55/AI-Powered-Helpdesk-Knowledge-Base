package vn.edu.hcmus.helpdesk.knowledge.port;

/**
 * Shared Public Port in Module Knowledge for generating text embeddings (Template 2 Section 3.3.3, Figure 3.3d).
 */
public interface EmbeddingProvider {

    int DIMENSION = 768;

    /** Generates one embedding for the supplied text. */
    EmbeddingResult embed(String text);
}
