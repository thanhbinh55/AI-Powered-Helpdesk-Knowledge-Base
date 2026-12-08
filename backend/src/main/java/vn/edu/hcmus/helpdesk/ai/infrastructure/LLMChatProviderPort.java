package vn.edu.hcmus.helpdesk.ai.infrastructure;

import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;

import java.time.Duration;
import java.util.List;

/** Drafts a reply from retrieved chunks. Implementations: {@link MockLLMProviderAdapter}, {@link LiveLLMProviderAdapter}. */
public interface LLMChatProviderPort {
    // v3: the live model cites numbered sources, which the adapter resolves to chunk IDs.
    String PROMPT_VERSION = "electronics-v3";

    /** Subject and messages are already redacted public text; INTERNAL notes never reach this point. */
    record Input(String subject, List<String> messages, List<RetrievedChunk> sources) {
    }

    /** answer == null with no citations means the model abstained. */
    record Draft(String answer, List<String> citedChunkIds, String modelName) {
    }

    Draft generateDraft(Input input, Duration remaining);
}
