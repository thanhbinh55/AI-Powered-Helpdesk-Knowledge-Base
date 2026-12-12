package vn.edu.hcmus.helpdesk.ticket.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.edu.hcmus.helpdesk.common.ai.JsonChatPort;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketPriority;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.hcmus.helpdesk.ticket.domain.TicketPriority.URGENT;

class TicketTriageEvaluationTest {
    private record Sample(String id, String group, String subject, String description,
                          String expectedCategory, TicketPriority expectedPriority, String notes) {}

    private record Metrics(int total, int categoryCorrect, double categoryAccuracy,
                           int nonOther, int falseOther, double falseOtherRate,
                           int urgentTP, int urgentFP, int urgentFN,
                           double urgentPrecision, double urgentRecall, double urgentF1,
                           List<String> categoryErrors, List<String> falseOtherIds,
                           List<String> falseUrgentIds, List<String> missedUrgentIds) {}

    @Test
    void evaluateOfflineAndVerifyTimeoutParity() throws IOException {
        var mapper = new ObjectMapper();
        Path dataset = Path.of("crawler/eval/triage/dataset.json");
        if (!Files.exists(dataset)) dataset = Path.of("..").resolve(dataset);
        var samples = mapper.readValue(dataset.toFile(), Sample[].class);
        assertThat(samples).hasSize(56).extracting(Sample::id).doesNotHaveDuplicates();

        var offline = new TicketTriage(Optional.empty(), new TicketAiBudget(1, 1));
        JsonChatPort timeout = (prompt, input, format, tokens, remaining) -> {
            throw new AppException(ErrorCode.AI_PROVIDER_TIMEOUT, "timeout", HttpStatus.GATEWAY_TIMEOUT);
        };
        var unavailable = new TicketTriage(Optional.of(timeout), new TicketAiBudget(1, samples.length));
        var user = new UUID(0, 1);
        var categoryErrors = new ArrayList<String>();
        var falseOther = new ArrayList<String>();
        var falseUrgent = new ArrayList<String>();
        var missedUrgent = new ArrayList<String>();
        int nonOther = 0;
        int tp = 0;
        for (var sample : samples) {
            var result = offline.classify(user, sample.subject(), sample.description(), List::of);
            assertThat(unavailable.classify(user, sample.subject(), sample.description(), List::of))
                    .as(sample.id()).isEqualTo(result);
            if (!sample.expectedCategory().equals("Khác")) nonOther++;
            if (!sample.expectedCategory().equals(result.category())) {
                categoryErrors.add(sample.id());
                if (result.category().equals("Khác")) falseOther.add(sample.id());
            }
            if (result.priority() == URGENT) {
                if (sample.expectedPriority() == URGENT) tp++;
                else falseUrgent.add(sample.id());
            } else if (sample.expectedPriority() == URGENT) {
                missedUrgent.add(sample.id());
            }
        }
        int correct = samples.length - categoryErrors.size();
        int fp = falseUrgent.size();
        int fn = missedUrgent.size();
        var metrics = new Metrics(samples.length, correct, (double) correct / samples.length,
                nonOther, falseOther.size(), (double) falseOther.size() / nonOther, tp, fp, fn,
                (double) tp / Math.max(1, tp + fp), (double) tp / (tp + fn), 2.0 * tp / (2 * tp + fp + fn),
                categoryErrors, falseOther, falseUrgent, missedUrgent);
        var baseline = mapper.readValue(dataset.resolveSibling("baseline-results.json").toFile(), Metrics.class);
        assertThat(metrics.categoryAccuracy()).isGreaterThan(baseline.categoryAccuracy());
        assertThat(metrics.falseOtherRate()).isLessThan(baseline.falseOtherRate());
        assertThat(metrics.urgentRecall()).isEqualTo(1.0);
        assertThat(metrics.falseUrgentIds()).isEmpty();
        assertThat(metrics.categoryErrors()).isEmpty();

        String output = System.getProperty("triage.output");
        if (output != null) {
            Files.writeString(Path.of(output), mapper.writerWithDefaultPrettyPrinter().writeValueAsString(metrics)
                    + "\n", StandardOpenOption.CREATE_NEW);
        }
    }
}
