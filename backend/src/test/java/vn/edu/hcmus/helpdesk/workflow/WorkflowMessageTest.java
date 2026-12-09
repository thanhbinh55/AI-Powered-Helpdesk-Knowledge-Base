package vn.edu.hcmus.helpdesk.workflow;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionCommandPort;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.ticket.application.TicketApplicationService;
import vn.edu.hcmus.helpdesk.ticket.domain.MessageVisibility;
import vn.edu.hcmus.helpdesk.ticket.port.TicketMessageDto;
import vn.edu.hcmus.helpdesk.workflow.api.WorkflowController;
import vn.edu.hcmus.helpdesk.workflow.application.ApplySuggestionWorkflowService;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = WorkflowController.class, properties = "app.security.allow-dev-actor-headers=true")
@Import(ApplySuggestionWorkflowService.class)
class WorkflowMessageTest {
    @Autowired MockMvc mvc;
    @MockBean TicketApplicationService tickets;
    @MockBean AISuggestionCommandPort ai;
    private final UUID ticketId = UUID.randomUUID();
    private final UUID suggestion = UUID.randomUUID();
    private final ActorPrincipal agent = new ActorPrincipal(UUID.randomUUID(), "agent@example.test", UserRole.AGENT, true);

    @Test
    void routesManualNoteWithoutConsultingAi() throws Exception {
        when(tickets.addMessage(agent, ticketId, "Note", MessageVisibility.INTERNAL))
                .thenReturn(reply("Note", MessageVisibility.INTERNAL, null));
        mvc.perform(message("{\"visibility\":\"INTERNAL\",\"body\":\"Note\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.authorRole").value("AGENT"))
                .andExpect(jsonPath("$.data.body").value("Note"));
        verifyNoInteractions(ai);
    }

    @Test
    void publicSuggestionLocksTicketThenSuggestionBeforeAppendingAndMarkingApplied() throws Exception {
        when(tickets.lockTicket(ticketId, agent)).thenReturn(Instant.EPOCH);
        when(tickets.appendSuggestionReply(eq(ticketId), eq(agent), eq(suggestion), eq("Edited"), any()))
                .thenReturn(reply("Edited", MessageVisibility.PUBLIC, suggestion));
        mvc.perform(message("""
                {"visibility":"PUBLIC","body":"Edited","suggestionId":"%s"}
                """.formatted(suggestion)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sourceSuggestionId").value(suggestion.toString()));
        var order = inOrder(tickets, ai);
        order.verify(tickets).lockTicket(ticketId, agent);
        order.verify(ai).lockGenerated(suggestion, ticketId, Instant.EPOCH);
        var now = ArgumentCaptor.forClass(Instant.class);
        order.verify(tickets).appendSuggestionReply(eq(ticketId), eq(agent), eq(suggestion), eq("Edited"), now.capture());
        order.verify(ai).markApplied(suggestion, now.getValue());
        order.verifyNoMoreInteractions();
    }

    @Test
    void rejectsSuggestionOnInternalNoteBeforeCallingEitherModule() throws Exception {
        mvc.perform(message("""
                {"visibility":"INTERNAL","body":"Note","suggestionId":"%s"}
                """.formatted(suggestion))).andExpect(status().isBadRequest());
        verifyNoInteractions(tickets, ai);
    }

    private TicketMessageDto reply(String body, MessageVisibility visibility, UUID source) {
        return new TicketMessageDto(UUID.randomUUID(), ticketId, agent.userId(), body, visibility, source, Instant.now());
    }

    private MockHttpServletRequestBuilder message(String json) {
        return post("/api/v1/tickets/{id}/messages", ticketId).contentType("application/json").content(json)
                .header("X-Actor-Id", agent.userId()).header("X-Actor-Role", "AGENT").header("X-Actor-Email", agent.email());
    }
}
