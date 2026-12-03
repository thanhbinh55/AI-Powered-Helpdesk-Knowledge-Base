package vn.edu.hcmus.helpdesk.workflow.application;

import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionCommandPort;
import vn.edu.hcmus.helpdesk.common.error.*;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.ticket.port.*;

@Service
@RequiredArgsConstructor
public class ApplySuggestionWorkflowService {
    private final TicketContextProvider tickets;
    private final ObjectProvider<AISuggestionCommandPort> suggestions;

    @Transactional
    public TicketMessageDto sendPublicReplyFromSuggestion(ActorPrincipal actor, UUID ticketId,
                                                         UUID suggestionId, String editedBody) {
        tickets.lockTicket(ticketId, actor);
        var ai = suggestions.getIfAvailable();
        if (ai == null) {
            throw new AppException(ErrorCode.AI_PROVIDER_ERROR, "Dịch vụ gợi ý chưa sẵn sàng.",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        ai.lockGenerated(suggestionId, ticketId);
        Instant now = Instant.now();
        var reply = tickets.appendSuggestionReply(ticketId, actor, suggestionId, editedBody, now);
        ai.markApplied(suggestionId, now);
        return reply;
    }
}
