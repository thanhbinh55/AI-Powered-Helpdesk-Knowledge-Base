package vn.edu.hcmus.helpdesk.workflow.application;

import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionCommandPort;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionDto;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.ticket.port.*;

@Service
@RequiredArgsConstructor
public class ApplySuggestionWorkflowService {
    private final TicketContextProvider tickets;
    private final AISuggestionCommandPort suggestions;

    @Transactional
    public TicketMessageDto sendPublicReplyFromSuggestion(ActorPrincipal actor, UUID ticketId,
                                                         UUID suggestionId, String editedBody) {
        Instant ticketUpdatedAt = tickets.lockTicket(ticketId, actor);
        suggestions.lockGenerated(suggestionId, ticketId, ticketUpdatedAt);
        Instant now = Instant.now();
        var reply = tickets.appendSuggestionReply(ticketId, actor, suggestionId, editedBody, now);
        suggestions.markApplied(suggestionId, now);
        return reply;
    }

    public AISuggestionDto discardSuggestion(ActorPrincipal actor, UUID suggestionId) {
        // The AI command resolves the ticket ID and locks ticket then suggestion in its own transaction.
        return suggestions.discard(suggestionId, actor);
    }
}
