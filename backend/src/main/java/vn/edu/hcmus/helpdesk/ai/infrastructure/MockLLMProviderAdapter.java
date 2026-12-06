package vn.edu.hcmus.helpdesk.ai.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** app.ai.mode=mock: deterministic Vietnamese draft that cites the top chunks as [1], [2] (CI and offline demo). */
@Component
@ConditionalOnProperty(name = "app.ai.mode", havingValue = "mock", matchIfMissing = true)
public class MockLLMProviderAdapter implements LLMChatProviderPort {
    public static final String MODEL_NAME = "mock-llm-v1";
    private static final int MAX_CITED = 2;
    private static final int EXCERPT_CHARS = 280;

    @Override
    public Draft generateDraft(Input input, Duration remaining) {
        if (input.sources().isEmpty()) {
            return new Draft(null, List.of(), MODEL_NAME);
        }
        var answer = new StringBuilder("Chào anh/chị, theo chính sách hiện hành của cửa hàng:\n");
        var cited = new ArrayList<String>();
        for (RetrievedChunk source : input.sources().subList(0, Math.min(MAX_CITED, input.sources().size()))) {
            cited.add(source.chunkId().toString());
            answer.append("- ").append(shorten(source.content())).append(" [").append(cited.size()).append("]\n");
        }
        answer.append("Anh/chị cần hỗ trợ thêm, vui lòng phản hồi lại phiếu này.");
        return new Draft(answer.toString(), cited, MODEL_NAME);
    }

    private static String shorten(String text) {
        // Footnote marks like [3] in the source would read as citations of this draft.
        String flat = text.strip().replaceAll("\\s+", " ").replaceAll("\\[(\\d+)]", "($1)");
        return flat.length() <= EXCERPT_CHARS ? flat : flat.substring(0, EXCERPT_CHARS).stripTrailing() + "…";
    }
}
