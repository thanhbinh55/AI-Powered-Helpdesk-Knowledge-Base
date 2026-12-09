package vn.edu.hcmus.helpdesk.ticket.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import vn.edu.hcmus.helpdesk.common.ai.JsonChatPort;
import vn.edu.hcmus.helpdesk.common.error.*;

import static org.assertj.core.api.Assertions.assertThat;

class TicketTriageTest {
    @ParameterizedTest
    @CsvSource({
            "Bảo hành tivi, Bảo hành, NORMAL",
            "Đổi trả TV, Đổi trả, NORMAL",
            "Ti vi mất nguồn, TV, URGENT",
            "TU LANH RO DIEN, Tủ lạnh, URGENT",
            "Máy giặt cháy nổ, Máy giặt, URGENT",
            "Điện thoại bị treo, Điện thoại, NORMAL",
            "Hỏi giờ mở cửa, Khác, NORMAL"
    })
    void mockUsesTheSameRulesWithoutNetwork(String description, String category, String priority) {
        var result = new TicketTriage(Optional.empty(), new TicketAiBudget(4, 5)).classify(java.util.UUID.randomUUID(), "Cần hỗ trợ", description, java.util.List::of);
        assertThat(result.category()).isEqualTo(category);
        assertThat(result.priority().name()).isEqualTo(priority);
    }

    @Test
    void liveClassificationUsesRedactedInputAndAThreeSecondBudget() {
        JsonChatPort live = (prompt, input, format, tokens, remaining) -> {
            assertThat(tokens).isEqualTo(64);
            assertThat(format).containsEntry("type", "json_schema");
            assertThat(remaining).isEqualTo(Duration.ofSeconds(3));
            assertThat(input.toString()).doesNotContain("khach@example.com");
            return new ObjectMapper().createObjectNode().put("category", "TV").put("priority", "NORMAL");
        };
        assertThat(new TicketTriage(Optional.of(live), new TicketAiBudget(4, 5)).classify(java.util.UUID.randomUUID(), "Màn hình tối", "Liên hệ khach@example.com", java.util.List::of).category())
                .isEqualTo("TV");
    }

    @Test
    void exhaustedSlotOrQuotaImmediatelyUsesRulesAndBoundsLiveInput() {
        var budget = new TicketAiBudget(1, 1);
        var user = java.util.UUID.randomUUID();
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        JsonChatPort live = (prompt, input, format, tokens, remaining) -> {
            calls.incrementAndGet();
            var fields = (java.util.Map<?, ?>) input;
            assertThat(fields.get("description").toString()).hasSizeLessThanOrEqualTo(1500).doesNotContain("Tên Mẫu");
            return new ObjectMapper().createObjectNode().put("category", "TV").put("priority", "NORMAL");
        };
        var triage = new TicketTriage(Optional.of(live), budget);
        var names = java.util.List.of("Tên Mẫu");
        var text = "Tên Mẫu " + "a".repeat(1800);
        budget.call(java.util.UUID.randomUUID(), () -> {
            assertThat(triage.classify(user, "Máy giặt", text, () -> names).category()).isEqualTo("Máy giặt");
            return true;
        });
        assertThat(triage.classify(user, "Máy giặt", text, () -> names).category()).isEqualTo("TV");
        assertThat(triage.classify(user, "Máy giặt", text, () -> names).category()).isEqualTo("Máy giặt");
        assertThat(calls.get()).isOne();
    }

    @Test
    void timeoutFallsBackButValidModelCategorySurvivesAPriorityMismatch() {
        JsonChatPort timeout = (prompt, input, format, tokens, remaining) -> {
            throw new AppException(ErrorCode.AI_PROVIDER_TIMEOUT, "timeout", HttpStatus.GATEWAY_TIMEOUT);
        };
        JsonChatPort incorrect = (prompt, input, format, tokens, remaining) ->
                new ObjectMapper().createObjectNode().put("category", "TV").put("priority", "NORMAL");
        for (var provider : java.util.List.of(timeout, incorrect)) {
            var result = new TicketTriage(Optional.of(provider), new TicketAiBudget(4, 5)).classify(java.util.UUID.randomUUID(), "Tủ lạnh", "Thiết bị bị rò điện", java.util.List::of);
            assertThat(result.category()).isEqualTo(provider == timeout ? "Tủ lạnh" : "TV");
            assertThat(result.priority().name()).isEqualTo("URGENT");
        }
    }
}
