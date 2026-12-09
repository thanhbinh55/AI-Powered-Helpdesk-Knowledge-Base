package vn.edu.hcmus.helpdesk.ticket.port;

import java.time.Instant;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;

/**
 * Public Port of Module Ticket (Template 2 Section 3.3.2, Figures 3.3a & 3.3c).
 * Used by Module AI to read sanitized public ticket context and by Workflow to enforce
 * fixed lock ordering: lockTicket (Step 1) -> lockGenerated (Step 2) -> appendSuggestionReply (Step 3).
 */
public interface TicketContextProvider {

    TicketContext getForSuggestion(UUID ticketId, ActorPrincipal actor);

    Instant lockTicket(UUID ticketId, ActorPrincipal actor);

    TicketMessageDto appendSuggestionReply(
            UUID ticketId,
            ActorPrincipal actor,
            UUID suggestionId,
            String editedBody,
            Instant now
    );
}
