package vn.edu.hcmus.helpdesk.ai.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hcmus.helpdesk.ai.application.AISuggestionApplicationService;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionStatus;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionDto;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionFeedbackDto;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.edu.hcmus.helpdesk.ai.domain.AISuggestionFeedbackRating.HELPFUL;
import static vn.edu.hcmus.helpdesk.ai.infrastructure.LLMChatProviderPort.PROMPT_VERSION;

/** MVP_CONTRACTS Section 8: {data} wrapper, error envelope and status codes on the Copilot routes. */
@WebMvcTest(controllers = AISuggestionController.class, properties = "app.security.allow-dev-actor-headers=true")
class AISuggestionControllerTest {
    private static final String ROUTE = "/api/v1/tickets/{ticketId}/ai-suggestions";
    private final UUID ticketId = UUID.randomUUID();
    private final UUID agentId = UUID.randomUUID();

    @Autowired
    private MockMvc mvc;
    @MockBean
    private AISuggestionApplicationService service;

    private static final String FEEDBACK = ROUTE + "/{suggestionId}/feedback";

    @Test
    void feedbackReturnsSavedRating() throws Exception {
        UUID id = UUID.randomUUID();
        var now = Instant.now();
        when(service.submitFeedback(any(ActorPrincipal.class), eq(ticketId), eq(id), eq(HELPFUL)))
                .thenReturn(new AISuggestionFeedbackDto(id, HELPFUL, now, now));

        mvc.perform(put(FEEDBACK, ticketId, id).header("X-Actor-Id", agentId).header("X-Actor-Role", "AGENT")
                        .contentType("application/json").content("{\"rating\":\"HELPFUL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suggestionId").value(id.toString()))
                .andExpect(jsonPath("$.data.rating").value("HELPFUL"))
                .andExpect(jsonPath("$.data.createdAt").exists())
                .andExpect(jsonPath("$.data.updatedAt").exists());
    }

    @Test
    void feedbackNeedsAuthentication() throws Exception {
        mvc.perform(put(FEEDBACK, ticketId, UUID.randomUUID())
                        .contentType("application/json").content("{\"rating\":\"HELPFUL\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"rating\":null}", "{\"rating\":\"\"}", "{\"rating\":\"BAD\"}"})
    void feedbackRejectsInvalidRating(String body) throws Exception {
        mvc.perform(put(FEEDBACK, ticketId, UUID.randomUUID()).header("X-Actor-Id", agentId)
                        .header("X-Actor-Role", "AGENT").contentType("application/json").content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        verifyNoInteractions(service);
    }

    @Test
    void generateReturns201WithTheSuggestionInData() throws Exception {
        when(service.generateSuggestion(any(ActorPrincipal.class), eq(ticketId))).thenReturn(dto());

        mvc.perform(post(ROUTE, ticketId).header("X-Actor-Id", agentId.toString()).header("X-Actor-Role", "AGENT"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.citations[0].citationOrder").value(1));
    }

    @Test
    void historyReturnsAListInData() throws Exception {
        when(service.listHistory(any(ActorPrincipal.class), eq(ticketId))).thenReturn(List.of(dto()));

        mvc.perform(get(ROUTE, ticketId).header("X-Actor-Id", agentId.toString()).header("X-Actor-Role", "AGENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].ticketId").value(ticketId.toString()))
                .andExpect(jsonPath("$.data[0].requesterName").value("Nhân viên thử"))
                .andExpect(jsonPath("$.data[0].requesterEmail").doesNotExist());
    }

    @Test
    void requestsWithoutAnActorAreUnauthorized() throws Exception {
        mvc.perform(post(ROUTE, ticketId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        verifyNoInteractions(service);
    }

    @Test
    void serviceErrorsUseTheErrorEnvelopeAndStatus() throws Exception {
        when(service.generateSuggestion(any(ActorPrincipal.class), eq(ticketId))).thenThrow(
                new AppException(ErrorCode.AI_RATE_LIMITED, "Trợ lý AI đang bận.", HttpStatus.TOO_MANY_REQUESTS));

        mvc.perform(post(ROUTE, ticketId).header("X-Actor-Id", agentId.toString()).header("X-Actor-Role", "AGENT"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("AI_RATE_LIMITED"));
    }

    private AISuggestionDto dto() {
        var citation = new AISuggestionDto.CitationDto(UUID.randomUUID(), UUID.randomUUID(), 1, 0.9,
                "Chính sách bảo hành tivi", "Bảo hành 24 tháng.", 2);
        return new AISuggestionDto(UUID.randomUUID(), ticketId, agentId, "Nhân viên thử", AISuggestionStatus.GENERATED,
                "Bảo hành 24 tháng [1].", "mock-llm-v1", PROMPT_VERSION, 12, null, Instant.now(), null,
                List.of(citation));
    }
}
