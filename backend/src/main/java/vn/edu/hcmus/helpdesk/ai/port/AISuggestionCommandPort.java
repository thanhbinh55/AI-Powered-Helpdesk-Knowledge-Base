package vn.edu.hcmus.helpdesk.ai.port;

import java.time.Instant;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;

/**
 * Public Port of Module AI (Template 2 Section 3.3.4, Figure 3.3a).
 * Participates in Workflow orchestration transactions following strict lock order:
 * (1) TicketContextProvider.lockTicket -> (2) AISuggestionCommandPort.lockGenerated ->
 * (3) TicketContextProvider.appendSuggestionReply -> (4) markApplied (or discard).
 */
public interface AISuggestionCommandPort {

    AISuggestionDto lockGenerated(UUID suggestionId, UUID ticketId, long ticketVersion);

    void markApplied(UUID suggestionId, Instant now);

    AISuggestionDto discard(UUID suggestionId, ActorPrincipal actor);
}
