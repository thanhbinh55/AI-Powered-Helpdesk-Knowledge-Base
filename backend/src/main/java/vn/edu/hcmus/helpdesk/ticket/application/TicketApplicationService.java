package vn.edu.hcmus.helpdesk.ticket.application;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.hcmus.helpdesk.common.api.CursorCodec;
import vn.edu.hcmus.helpdesk.common.api.CursorPageResponse;
import vn.edu.hcmus.helpdesk.common.api.PageResponse;
import vn.edu.hcmus.helpdesk.common.ai.PromptRedactor;
import vn.edu.hcmus.helpdesk.common.error.*;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;
import vn.edu.hcmus.helpdesk.ticket.domain.*;
import vn.edu.hcmus.helpdesk.ticket.infrastructure.*;
import vn.edu.hcmus.helpdesk.ticket.infrastructure.TicketMessageRepository.MessageView;
import vn.edu.hcmus.helpdesk.ticket.port.*;

@Service
@RequiredArgsConstructor
public class TicketApplicationService implements TicketContextProvider {
    private final jakarta.persistence.EntityManager entityManager;
    private final TicketRepository tickets;
    private final ClaimReceipt claimReceipts;
    private final TicketMessageRepository messages;
    private final TicketEventRepository events;
    private final TicketTriage triage;
    private final TransactionTemplate transactions;
    private final UserPrincipalPort principals;

    public TicketDto createTicket(ActorPrincipal actor, String subject, String description) {
        return createTicket(actor, subject, description, null);
    }

    public TicketDto createTicket(ActorPrincipal actor, String subject, String description, MultipartFile file) {
        require(actor.isCustomer());
        var attachment = file == null ? null : TicketAttachment.read(file);
        var classification = triage.classify(actor.userId(), subject, description,
                () -> transactions.execute(tx -> userNames(Set.of(actor.userId())).values()));
        return transactions.execute(status -> persistTicket(actor, subject, description, classification, attachment));
    }

    private TicketDto persistTicket(ActorPrincipal actor, String subject, String description,
                                    TicketTriage.Result classification, TicketAttachment attachment) {
        UUID recommendation = principals.findLeastLoadedEnabledAgent().map(UserPrincipalPort.AgentCandidate::id).orElse(null);
        Instant now = Instant.now();
        String number = "HD-" + tickets.nextTicketNumber();
        Ticket ticket = tickets.save(Ticket.createNew(number, actor.userId(), subject, classification.category(),
                classification.priority(), recommendation, now));
        messages.save(TicketMessage.createPublic(ticket.getId(), actor.userId(), description, null, now));
        record(ticket, actor, TicketEventType.TICKET_CREATED, null, state(ticket.getStatus()), now);
        if (attachment != null) {
            tickets.addAttachment(ticket.getId(), attachment.filename(), attachment.content());
        }
        return toDto(ticket, actor);
    }

    @Transactional(readOnly = true)
    public TicketAnalyticsDto getTicketSummary(ActorPrincipal actor) {
        require(actor.enabled() && actor.isAdmin());
        var counts = new EnumMap<TicketStatus, Long>(TicketStatus.class);
        var byAssignee = new ArrayList<TicketAnalyticsDto.AssigneeCount>();
        long unassigned = 0;
        long total = 0;
        Instant generatedAt = Instant.now();
        for (var row : tickets.countByStatusAndAssignee()) {
            if (row.getStatus() != null) {
                counts.put(TicketStatus.valueOf(row.getStatus()), row.getTicketCount());
                total += row.getTicketCount();
            } else if (row.getAgentId() == null) {
                unassigned = row.getTicketCount();
            } else {
                byAssignee.add(new TicketAnalyticsDto.AssigneeCount(
                        row.getAgentId(), row.getAgentName(), row.getEnabled(), row.getTicketCount()));
            }
        }
        var byStatus = Arrays.stream(TicketStatus.values())
                .map(status -> new TicketAnalyticsDto.StatusCount(status, counts.getOrDefault(status, 0L)))
                .toList();
        return new TicketAnalyticsDto(generatedAt, total, byStatus, byAssignee, unassigned);
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketDto> listTickets(ActorPrincipal actor, TicketListQuery criteria, int page, int size) {
        var paging = criteria.paging(page, size);
        UUID assignee = parseAssignee(actor, criteria.assignedTo());
        Page<Ticket> result = tickets.findAll((root, query, cb) -> buildTicketPredicate(actor, criteria, assignee, root, cb), paging);
        Map<UUID, String> names = userNames(result.getContent());
        var eligible = eligibleRecommendations(result.getContent(), actor);
        return PageResponse.from(result.map(t -> TicketDto.from(t, names, eligible, openClaimReceipt(t, actor), null)));
    }

    /** Keyset-paginated ticket feed for cursor-based infinite scroll. */
    @Transactional(readOnly = true)
    public CursorPageResponse<TicketDto> listTicketsByCursor(
            ActorPrincipal actor, TicketListQuery criteria, String cursor, int size) {
        criteria.validateCursorParams(size);
        UUID assignee = parseAssignee(actor, criteria.assignedTo());
        TicketListQuery.Order order = criteria.effectiveOrder();
        Instant cursorTime = null;
        UUID cursorId = null;
        if (cursor != null && !cursor.isBlank()) {
            String[] parts = CursorCodec.decode(cursor, 4);
            if (!order.name().equals(parts[0])) {
                throw CursorCodec.invalidCursor();
            }
            cursorTime = CursorCodec.parseInstant(parts[1], parts[2]);
            cursorId = CursorCodec.parseUuid(parts[3]);
        }

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Ticket> cq = cb.createQuery(Ticket.class);
        Root<Ticket> root = cq.from(Ticket.class);
        Predicate base = buildTicketPredicate(actor, criteria, assignee, root, cb);
        String field = order.field();
        if (cursorTime != null && cursorId != null) {
            var timePath = root.<Instant>get(field);
            var idPath = root.<UUID>get("id");
            Predicate keyset = order.descending()
                    ? cb.or(cb.lessThan(timePath, cursorTime),
                            cb.and(cb.equal(timePath, cursorTime), cb.lessThan(idPath, cursorId)))
                    : cb.or(cb.greaterThan(timePath, cursorTime),
                            cb.and(cb.equal(timePath, cursorTime), cb.greaterThan(idPath, cursorId)));
            cq.where(base, keyset);
        } else {
            cq.where(base);
        }
        cq.orderBy(
                order.descending() ? cb.desc(root.get(field)) : cb.asc(root.get(field)),
                order.descending() ? cb.desc(root.get("id")) : cb.asc(root.get("id")));

        List<Ticket> rows = entityManager.createQuery(cq).setMaxResults(size + 1).getResultList();
        boolean hasNext = rows.size() > size;
        List<Ticket> pageRows = hasNext ? rows.subList(0, size) : rows;
        String nextCursor = null;
        if (hasNext && !pageRows.isEmpty()) {
            Ticket last = pageRows.getLast();
            Instant sortTime = "createdAt".equals(field) ? last.getCreatedAt() : last.getUpdatedAt();
            nextCursor = CursorCodec.encode(
                    order.name(),
                    Long.toString(sortTime.getEpochSecond()),
                    Integer.toString(sortTime.getNano()),
                    last.getId().toString());
        }
        Long totalElements = (cursor == null || cursor.isBlank())
                ? tickets.count((r, q, builder) -> buildTicketPredicate(actor, criteria, assignee, r, builder))
                : null;
        Map<UUID, String> names = userNames(pageRows);
        var eligible = eligibleRecommendations(pageRows, actor);
        List<TicketDto> dtos = pageRows.stream()
                .map(t -> TicketDto.from(t, names, eligible, openClaimReceipt(t, actor), null))
                .toList();
        return CursorPageResponse.of(dtos, size, hasNext, nextCursor, totalElements);
    }

    private Predicate buildTicketPredicate(ActorPrincipal actor, TicketListQuery criteria, UUID assignee,
                                           Root<Ticket> root, CriteriaBuilder cb) {
        List<Predicate> filters = new ArrayList<>();
        if (actor.isCustomer()) filters.add(cb.equal(root.get("requesterId"), actor.userId()));
        if (actor.isAgent()) {
            filters.add(cb.or(cb.equal(root.get("assignedAgentId"), actor.userId()),
                    cb.and(cb.equal(root.get("status"), TicketStatus.OPEN), cb.isNull(root.get("assignedAgentId")))));
        }
        if (criteria.status() != null) filters.add(cb.equal(root.get("status"), criteria.status()));
        if (assignee != null) filters.add(cb.equal(root.get("assignedAgentId"), assignee));
        if (criteria.createdFrom() != null) {
            filters.add(cb.greaterThanOrEqualTo(root.get("createdAt"), criteria.createdFrom()));
        }
        if (criteria.createdBefore() != null) {
            filters.add(cb.lessThan(root.get("createdAt"), criteria.createdBefore()));
        }
        String keyword = criteria.q();
        if (keyword != null && !keyword.isBlank()) {
            String term = keyword.strip().toLowerCase(Locale.ROOT);
            filters.add(cb.or(cb.gt(cb.locate(cb.lower(root.get("subject")), term), 0),
                    cb.gt(cb.locate(cb.lower(root.get("ticketNumber")), term), 0)));
        }
        return cb.and(filters.toArray(Predicate[]::new));
    }

    private UUID parseAssignee(ActorPrincipal actor, String value) {
        if (value == null) return null;
        if ("me".equals(value)) return actor.userId();
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Mã nhân viên không hợp lệ.");
        }
    }

    @Transactional(readOnly = true)
    public TicketDto getTicket(ActorPrincipal actor, UUID id) {
        return toDto(visibleTicket(actor, id), actor);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TicketRepository.AttachmentView downloadAttachment(ActorPrincipal actor, UUID id) {
        visibleTicket(actor, id);
        return tickets.attachment(id).orElseThrow(() -> AppException.notFound("Phiếu không có tệp đính kèm."));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TicketSummaryService.Snapshot summarySnapshot(ActorPrincipal actor, UUID id) {
        require(actor.isAgent() || actor.isAdmin());
        ActorPrincipal current = principals.loadActiveActor(actor.userId());
        require(current.role() == actor.role());
        Ticket ticket = find(id);
        entityManager.refresh(ticket);
        requireSummaryAccess(current, ticket);
        return snapshot(ticket);
    }

    private void requireSummaryAccess(ActorPrincipal actor, Ticket ticket) {
        if (ticket.getStatus() != TicketStatus.OPEN || ticket.getAssignedAgentId() != null) staffAccess(ticket, actor);
    }

    private TicketSummaryService.Snapshot snapshot(Ticket ticket) {
        String cached = Objects.equals(ticket.getAiSummaryVersion(), ticket.getVersion()) ? ticket.getAiSummary() : null;
        var names = List.copyOf(userNames(List.of(ticket)).values());
        var conversation = messages.summaryThread(ticket.getId()).stream().map(m -> new TicketSummaryService.Message(
                m.getAuthorRole(), PromptRedactor.redact(m.getBody(), 600, names))).toList();
        return new TicketSummaryService.Snapshot(ticket.getVersion(), cached, PromptRedactor.redact(ticket.getSubject(), 150, names),
                ticket.getStatus(), conversation, names);
    }

    @Transactional(timeout = 2)
    public String publishSummary(ActorPrincipal actor, UUID id, TicketSummaryService.Snapshot original, String encoded) {
        require(actor.isAgent() || actor.isAdmin());
        require(tickets.lockEnabledStaff(actor.userId(), actor.role().name()).isPresent());
        Ticket ticket = locked(id);
        entityManager.refresh(ticket);
        requireSummaryAccess(actor, ticket);
        var current = snapshot(ticket);
        // Internal notes can advance the ticket version without changing any input to the summary.
        if (!original.subject().equals(current.subject()) || original.status() != current.status()
                || !original.messages().equals(current.messages()) || !Set.copyOf(original.names()).equals(Set.copyOf(current.names()))) {
            throw conflict();
        }
        if (current.cached() != null && !Objects.equals(current.cached(), original.cached())) return current.cached();
        tickets.storeSummary(id, ticket.getVersion(), encoded);
        return encoded;
    }

    @Transactional
    public TicketDto claimTicket(ActorPrincipal actor, UUID id, long version) {
        return claimTicket(actor, id, version, null);
    }

    @Transactional
    public TicketDto claimTicket(ActorPrincipal actor, UUID id, long version, String receipt) {
        require(actor.isAgent());
        Ticket current = find(id);
        if (!inOpenQueue(current) && !actor.userId().equals(current.getAssignedAgentId())) {
            if (claimReceipts.matches(receipt, actor.userId(), id, version)) {
                throw AppException.conflict(ErrorCode.TICKET_ALREADY_CLAIMED, "Phiếu không còn trong hàng đợi.");
            }
            throw missing();
        }
        Instant now = Instant.now();
        if (tickets.claim(id, actor.userId(), version, now) != 1) {
            throw conflict();
        }
        Ticket ticket = find(id);
        record(ticket, actor, TicketEventType.CLAIMED, state(TicketStatus.OPEN), assignment(ticket), now);
        return toDto(ticket, actor);
    }

    @Transactional
    public TicketDto assignTicket(ActorPrincipal actor, UUID id, UUID agentId, long version) {
        require(actor.isAdmin());
        Ticket ticket = find(id);
        checkVersion(ticket, version);
        if (tickets.findActiveAgentForAssignment(agentId).isEmpty()) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Hãy chọn nhân viên hỗ trợ đang hoạt động.");
        }
        Instant now = Instant.now();
        var before = assignment(ticket);
        var type = ticket.getAssignedAgentId() == null ? TicketEventType.ASSIGNED : TicketEventType.REASSIGNED;
        ticket.assignToAgent(agentId, now);
        tickets.flush();
        record(ticket, actor, type, before, assignment(ticket), now);
        return toDto(ticket, actor);
    }

    @Transactional
    public TicketDto updatePriority(ActorPrincipal actor, UUID id, TicketPriority priority, long version) {
        Ticket ticket = visibleTicket(actor, id);
        require(actor.isAdmin() || (actor.isAgent() && actor.userId().equals(ticket.getAssignedAgentId())));
        checkVersion(ticket, version);
        TicketPriority before = ticket.getPriority();
        Instant now = Instant.now();
        if (ticket.changePriority(priority, now)) {
            tickets.flush();
            record(ticket, actor, TicketEventType.PRIORITY_CHANGED,
                    Map.of("priority", before.name()), Map.of("priority", priority.name()), now);
        }
        return toDto(ticket, actor);
    }

    @Transactional
    public TicketDto transitionTicket(ActorPrincipal actor, UUID id, TicketAction action, long version) {
        return transitionTicket(actor, id, action, version, null);
    }

    @Transactional
    public TicketDto transitionTicket(ActorPrincipal actor, UUID id, TicketAction action, long version, String question) {
        Ticket ticket = visibleTicket(actor, id);
        if (actor.isAgent() && !actor.userId().equals(ticket.getAssignedAgentId())) {
            throw AppException.forbidden(ErrorCode.FORBIDDEN, "Hãy nhận xử lý phiếu trước.");
        }
        checkVersion(ticket, version);
        Instant now = Instant.now();
        TicketStatus before = ticket.getStatus();
        ticket.applyTransition(action, actor.role(), now);
        if (action == TicketAction.WAIT_CUSTOMER) {
            append(ticket, actor, question, MessageVisibility.PUBLIC, null, now);
        }
        tickets.flush();
        statusChanged(ticket, actor, before, now);
        return toDto(ticket, actor);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<MessageView> listMessages(ActorPrincipal actor, UUID id) {
        Ticket ticket = visibleTicket(actor, id);
        if (actor.isCustomer() || (actor.isAgent() && ticket.getAssignedAgentId() == null)) {
            return messages.publicThread(id);
        }
        return messages.staffThread(id);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<TicketEventRepository.StatusChange> customerStatusChanges(ActorPrincipal actor, UUID id) {
        require(actor.isCustomer());
        visibleTicket(actor, id);
        return events.statusChanges(id);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<TicketEventDto> listEvents(ActorPrincipal actor, UUID id) {
        require(!actor.isCustomer());
        staffAccess(find(id), actor);
        List<TicketEvent> raw = events.findByTicketIdOrderByCreatedAtAscIdAsc(id);
        Set<UUID> userIds = new HashSet<>();
        for (TicketEvent e : raw) {
            if (e.getActorId() != null) userIds.add(e.getActorId());
            collectAssignedId(e.getOldValue(), userIds);
            collectAssignedId(e.getNewValue(), userIds);
        }
        Map<UUID, String> names = userNames(userIds);
        return raw.stream().map(e -> TicketEventDto.from(e, names)).toList();
    }

    private TicketDto toDto(Ticket ticket, ActorPrincipal actor) {
        return TicketDto.from(ticket, userNames(List.of(ticket)), eligibleRecommendations(List.of(ticket), actor),
                openClaimReceipt(ticket, actor), tickets.attachmentName(ticket.getId()).orElse(null));
    }

    private static boolean inOpenQueue(Ticket ticket) {
        return ticket.getStatus() == TicketStatus.OPEN && ticket.getAssignedAgentId() == null;
    }

    private String openClaimReceipt(Ticket ticket, ActorPrincipal actor) {
        return actor.isAgent() && inOpenQueue(ticket)
                ? claimReceipts.issue(actor.userId(), ticket.getId(), ticket.getVersion()) : null;
    }

    private Map<UUID, String> eligibleRecommendations(List<Ticket> list, ActorPrincipal actor) {
        if (!actor.isAdmin()) return Map.of();
        var ids = list.stream().filter(t -> t.getStatus() == TicketStatus.OPEN && t.getAssignedAgentId() == null)
                .map(Ticket::getRecommendedAgentId).filter(Objects::nonNull).distinct().toList();
        Map<UUID, String> eligible = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] row : tickets.findEnabledAgentNames(ids)) {
                eligible.put(UUID.fromString(row[0].toString()), (String) row[1]);
            }
        }
        return eligible;
    }

    private Map<UUID, String> userNames(List<Ticket> list) {
        Set<UUID> ids = new HashSet<>();
        for (Ticket t : list) {
            ids.add(t.getRequesterId());
            if (t.getAssignedAgentId() != null) ids.add(t.getAssignedAgentId());
        }
        return userNames(ids);
    }

    private Map<UUID, String> userNames(Set<UUID> userIds) {
        Map<UUID, String> names = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (Object[] row : events.findUserNamesByIds(userIds)) {
                if (row[0] instanceof UUID uid && row[1] instanceof String fullName) {
                    names.put(uid, fullName);
                } else if (row[0] != null && row[1] != null) {
                    names.put(UUID.fromString(row[0].toString()), row[1].toString());
                }
            }
        }
        return names;
    }

    private void collectAssignedId(Map<String, String> values, Set<UUID> sink) {
        if (values == null) return;
        String agentId = values.get("assignedAgentId");
        if (agentId == null || agentId.isBlank()) return;
        try {
            sink.add(UUID.fromString(agentId));
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Transactional
    public TicketMessageDto addMessage(ActorPrincipal actor, UUID id, String body, MessageVisibility visibility) {
        Ticket ticket = locked(id);
        if (actor.isCustomer()) {
            if (!actor.userId().equals(ticket.getRequesterId())) throw missing();
            require(visibility == MessageVisibility.PUBLIC);
        } else {
            staffAccess(ticket, actor);
        }
        return append(ticket, actor, body, visibility, null, Instant.now());
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TicketContext getForSuggestion(UUID id, ActorPrincipal actor) {
        Ticket t = find(id);
        staffAccess(t, actor);
        var thread = messages.publicThread(id).stream()
                .map(m -> new TicketContext.PublicMessageItem(m.getId(), m.getAuthorId(), m.getAuthorRole(),
                        m.getBody(), m.getCreatedAt())).toList();
        return new TicketContext(id, t.getTicketNumber(), t.getSubject(), t.getStatus(), t.getRequesterId(),
                t.getAssignedAgentId(), t.getVersion(), thread);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public long lockTicket(UUID id, ActorPrincipal actor) {
        require(actor.enabled() && (actor.isAdmin() || actor.isAgent()));
        if (tickets.lockEnabledStaff(actor.userId(), actor.role().name()).isEmpty()) {
            throw AppException.forbidden(ErrorCode.ACCOUNT_DISABLED, "Tài khoản không còn hoạt động.");
        }
        Ticket ticket = locked(id);
        staffAccess(ticket, actor);
        ensureWritable(ticket, actor, MessageVisibility.PUBLIC);
        return ticket.getVersion();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public TicketMessageDto appendSuggestionReply(UUID id, ActorPrincipal actor, UUID suggestionId,
                                                 String editedBody, Instant now) {
        Ticket ticket = find(id); // Workflow already holds the ticket row lock.
        staffAccess(ticket, actor);
        return append(ticket, actor, editedBody, MessageVisibility.PUBLIC, suggestionId, now);
    }

    private TicketMessageDto append(Ticket ticket, ActorPrincipal actor, String body, MessageVisibility visibility,
                                    UUID suggestionId, Instant now) {
        ensureWritable(ticket, actor, visibility);
        if (body == null || body.isBlank() || body.length() > 5000) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Nội dung cần từ 1 đến 5000 ký tự.");
        }
        UUID id = ticket.getId();
        var message = messages.save(visibility == MessageVisibility.INTERNAL
                ? TicketMessage.createInternalNote(id, actor.userId(), body, now)
                : TicketMessage.createPublic(id, actor.userId(), body, suggestionId, now));
        if (actor.isCustomer() && ticket.resumeOnCustomerReply(now)) {
            statusChanged(ticket, actor, TicketStatus.WAITING_CUSTOMER, now);
        }
        ticket.messageAdded(now);
        return new TicketMessageDto(message.getId(), id, actor.userId(), body, visibility, suggestionId, now);
    }

    private void ensureWritable(Ticket t, ActorPrincipal actor, MessageVisibility visibility) {
        if (!t.canAcceptMessage(actor.role(), visibility)) {
            String message = t.getStatus() == TicketStatus.OPEN && !actor.isCustomer()
                    ? "Phân công phiếu trước khi gửi phản hồi cho khách hàng."
                    : "Phiếu đã ngừng nhận tin nhắn.";
            throw AppException.conflict(ErrorCode.INVALID_TICKET_TRANSITION, message);
        }
    }

    private Ticket visibleTicket(ActorPrincipal actor, UUID id) {
        Ticket t = find(id);
        if (actor.isCustomer() && !actor.userId().equals(t.getRequesterId())) throw missing();
        if (actor.isAgent() && !inOpenQueue(t)) {
            staffAccess(t, actor);
        }
        return t;
    }

    private void staffAccess(Ticket t, ActorPrincipal actor) {
        require(!actor.isCustomer());
        if (actor.isAgent() && !actor.userId().equals(t.getAssignedAgentId())) throw missing();
    }

    private Ticket find(UUID id) {
        return tickets.findById(id).orElseThrow(TicketApplicationService::missing);
    }

    private Ticket locked(UUID id) {
        return tickets.lockById(id).orElseThrow(TicketApplicationService::missing);
    }

    private static void require(boolean allowed) {
        if (!allowed) throw AppException.forbidden(ErrorCode.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này.");
    }

    private static AppException missing() {
        return AppException.notFound("Không tìm thấy phiếu.");
    }

    private static AppException conflict() {
        return AppException.conflict(ErrorCode.TICKET_VERSION_CONFLICT, "Phiếu đã thay đổi. Vui lòng tải lại.");
    }

    private static void checkVersion(Ticket t, long version) {
        if (t.getVersion() != version) throw conflict();
    }

    private static Map<String, String> state(TicketStatus status) {
        return Map.of("status", status.name());
    }

    private static Map<String, String> assignment(Ticket t) {
        if (t.getAssignedAgentId() == null) return state(t.getStatus());
        return Map.of("status", t.getStatus().name(), "assignedAgentId", t.getAssignedAgentId().toString());
    }

    private void statusChanged(Ticket t, ActorPrincipal actor, TicketStatus before, Instant now) {
        record(t, actor, TicketEventType.STATUS_CHANGED, state(before), state(t.getStatus()), now);
    }

    private void record(Ticket t, ActorPrincipal actor, TicketEventType type, Map<String, String> before,
                        Map<String, String> after, Instant now) {
        events.save(TicketEvent.record(t.getId(), actor.userId(), type, before, after, now));
    }
}
