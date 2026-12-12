package vn.edu.hcmus.helpdesk.ticket.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.UserRole;

@Entity
@Table(name = "tickets")
@Getter
public class Ticket {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String ticketNumber;
    private UUID requesterId;
    private UUID assignedAgentId;
    private UUID recommendedAgentId;
    @Column(length = 60)
    private String category;
    @Column(columnDefinition = "text", insertable = false, updatable = false)
    private String aiSummary;
    @Column(insertable = false, updatable = false)
    private Long aiSummaryVersion;
    private String subject;
    @Enumerated(EnumType.STRING)
    private TicketStatus status;
    @Enumerated(EnumType.STRING)
    private TicketPriority priority;
    @Version
    private long version;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant resolvedAt;
    private Instant closedAt;

    protected Ticket() {}

    public static Ticket createNew(String ticketNumber, UUID requesterId, String subject, String category,
                                   TicketPriority priority, UUID recommendedAgentId, Instant now) {
        Ticket ticket = new Ticket();
        ticket.ticketNumber = ticketNumber;
        ticket.requesterId = requesterId;
        ticket.subject = subject;
        ticket.status = TicketStatus.OPEN;
        ticket.category = category;
        ticket.priority = priority;
        ticket.recommendedAgentId = recommendedAgentId;
        ticket.createdAt = ticket.updatedAt = now;
        return ticket;
    }

    public void assignToAgent(UUID agentId, Instant now) {
        if (status == TicketStatus.OPEN) {
            status = TicketStatus.IN_PROGRESS;
        } else if (status != TicketStatus.IN_PROGRESS && status != TicketStatus.WAITING_CUSTOMER) {
            throw invalidTransition();
        }
        assignedAgentId = agentId;
        updatedAt = now;
    }

    public boolean changePriority(TicketPriority next, Instant now) {
        if (status == TicketStatus.RESOLVED || status == TicketStatus.CLOSED) throw invalidTransition();
        if (priority == next) return false;
        priority = next;
        updatedAt = now;
        return true;
    }

    public TicketStatus applyTransition(TicketAction action, UserRole role, Instant now) {
        boolean allowed = switch (action) {
            case CLOSE -> role == UserRole.CUSTOMER || role == UserRole.ADMIN;
            case REOPEN -> role == UserRole.CUSTOMER;
            case RESOLVE, WAIT_CUSTOMER -> role == UserRole.AGENT || role == UserRole.ADMIN;
            default -> throw invalidTransition();
        };
        if (!allowed) {
            throw AppException.forbidden(ErrorCode.FORBIDDEN, "Vai trò này không được thực hiện thao tác.");
        }
        if ((action == TicketAction.CLOSE || action == TicketAction.REOPEN) && status == TicketStatus.RESOLVED) {
            if (action == TicketAction.CLOSE) {
                closedAt = now;
                status = TicketStatus.CLOSED;
            } else {
                resolvedAt = null;
                status = TicketStatus.IN_PROGRESS;
            }
        } else if (action == TicketAction.WAIT_CUSTOMER && status == TicketStatus.IN_PROGRESS) {
            status = TicketStatus.WAITING_CUSTOMER;
        } else if (action == TicketAction.RESOLVE && status == TicketStatus.IN_PROGRESS) {
            resolvedAt = now;
            status = TicketStatus.RESOLVED;
        } else {
            throw invalidTransition();
        }
        updatedAt = now;
        return status;
    }

    public boolean resumeOnCustomerReply(Instant now) {
        if (status != TicketStatus.WAITING_CUSTOMER) return false;
        status = TicketStatus.IN_PROGRESS;
        updatedAt = now;
        return true;
    }

    public boolean canAcceptMessage(UserRole role, MessageVisibility visibility) {
        if (status == TicketStatus.CLOSED || status == TicketStatus.RESOLVED) return false;
        if (role == UserRole.CUSTOMER) return visibility == MessageVisibility.PUBLIC;
        if (visibility == MessageVisibility.INTERNAL) return true;
        return status == TicketStatus.IN_PROGRESS || status == TicketStatus.WAITING_CUSTOMER;
    }

    public void messageAdded(Instant now) {
        updatedAt = now;
    }

    private static AppException invalidTransition() {
        return AppException.conflict(ErrorCode.INVALID_TICKET_TRANSITION, "Trạng thái phiếu không cho phép thao tác này.");
    }
}
