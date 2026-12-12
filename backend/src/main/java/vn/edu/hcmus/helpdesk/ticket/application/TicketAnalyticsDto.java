package vn.edu.hcmus.helpdesk.ticket.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketStatus;

public record TicketAnalyticsDto(
        Instant generatedAt,
        long totalTickets,
        List<StatusCount> byStatus,
        List<AssigneeCount> byAssignee,
        long unassignedCount
) {
    public record StatusCount(TicketStatus status, long count) {}
    public record AssigneeCount(UUID agentId, String agentName, boolean enabled, long count) {}
}
