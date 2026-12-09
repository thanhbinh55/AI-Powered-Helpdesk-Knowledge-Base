package vn.edu.hcmus.helpdesk.ticket.application;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.ticket.domain.*;

public record TicketDto(UUID id, String ticketNumber, UUID requesterId, UUID assignedAgentId, String subject,
                        TicketStatus status, TicketPriority priority, long version, Instant createdAt,
                        Instant updatedAt, Instant resolvedAt, Instant closedAt,
                        String requesterName, String assignedAgentName, String category,
                        UUID recommendedAgentId, String recommendedAgentName) {
    static TicketDto from(Ticket t, Map<UUID, String> names, Map<UUID, String> eligible) {
        UUID recommendation = t.getRecommendedAgentId() != null && eligible.containsKey(t.getRecommendedAgentId())
                && t.getStatus() == TicketStatus.OPEN && t.getAssignedAgentId() == null ? t.getRecommendedAgentId() : null;
        return new TicketDto(t.getId(), t.getTicketNumber(), t.getRequesterId(), t.getAssignedAgentId(),
                t.getSubject(), t.getStatus(), t.getPriority(), t.getVersion(), t.getCreatedAt(),
                t.getUpdatedAt(), t.getResolvedAt(), t.getClosedAt(),
                names.get(t.getRequesterId()), names.get(t.getAssignedAgentId()), t.getCategory(),
                recommendation, recommendation == null ? null : eligible.get(recommendation));
    }
}
