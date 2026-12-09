package vn.edu.hcmus.helpdesk.ai.domain;

import org.junit.jupiter.api.Test;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AISuggestionTest {
    private final Instant now = Instant.parse("2026-12-01T08:00:00Z");

    @Test
    void onlyAGeneratedSuggestionCanBeAppliedOrDiscardedAndOnlyOnce() {
        AISuggestion suggestion = generated();
        suggestion.markApplied(now);
        assertThat(suggestion.getStatus()).isEqualTo(AISuggestionStatus.APPLIED);
        assertThat(suggestion.getAppliedAt()).isEqualTo(now);

        assertNotApplicable(() -> suggestion.markApplied(now));
        assertNotApplicable(suggestion::markDiscarded);
        assertNotApplicable(() -> AISuggestion.insufficientEvidence(UUID.randomUUID(), UUID.randomUUID(), "v1", 5, now)
                .markApplied(now));
    }

    @Test
    void generatedSuggestionNeedsTextAndCitations() {
        assertThatThrownBy(() -> AISuggestion.generated(UUID.randomUUID(), UUID.randomUUID(), "Trả lời", "m", "v1", 0L, 5,
                now, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    private AISuggestion generated() {
        var chunk = new RetrievedChunk(UUID.randomUUID(), UUID.randomUUID(), "Bảo hành", 0, null, "24 tháng.", 0.9);
        return AISuggestion.generated(UUID.randomUUID(), UUID.randomUUID(), "Bảo hành 24 tháng [1].", "m", "v1", 0L, 5,
                now, List.of(chunk));
    }

    private static void assertNotApplicable(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(AppException.class,
                error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.SUGGESTION_NOT_APPLICABLE));
    }
}
