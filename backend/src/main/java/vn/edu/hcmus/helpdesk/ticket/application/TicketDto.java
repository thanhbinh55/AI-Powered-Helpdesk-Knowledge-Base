package vn.edu.hcmus.helpdesk.ticket.application;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.ticket.domain.*;

public record TicketDto(UUID id, String ticketNumber, UUID requesterId, UUID assignedAgentId, String subject,
                        TicketStatus status, TicketPriority priority, long version, Instant createdAt,
                        Instant updatedAt, Instant resolvedAt, Instant closedAt,
                        String requesterName, String assignedAgentName, String category,
                        UUID recommendedAgentId, String recommendedAgentName) {
    static TicketDto from(Ticket t, Map<UUID, String> names, ActorPrincipal actor) {
        UUID recommendation = actor.isCustomer() ? null : t.getRecommendedAgentId();
        return new TicketDto(t.getId(), t.getTicketNumber(), t.getRequesterId(), t.getAssignedAgentId(),
                t.getSubject(), t.getStatus(), t.getPriority(), t.getVersion(), t.getCreatedAt(),
                t.getUpdatedAt(), t.getResolvedAt(), t.getClosedAt(),
                names.get(t.getRequesterId()), names.get(t.getAssignedAgentId()), t.getCategory(),
                recommendation, names.get(recommendation));
    }
}
