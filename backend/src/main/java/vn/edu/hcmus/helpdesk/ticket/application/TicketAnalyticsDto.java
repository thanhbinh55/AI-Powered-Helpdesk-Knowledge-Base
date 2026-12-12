package vn.edu.hcmus.helpdesk.ticket.application;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketStatus;

public record TicketAnalyticsDto(
        Instant generatedAt,
        long totalTickets,
        Map<TicketStatus, Long> byStatus,
        List<AssigneeCount> byAssignee
) {
    /** The unassigned group has a null agentId and enabled flag. */
    public record AssigneeCount(UUID agentId, String agentName, Boolean enabled, long count) {}
}
