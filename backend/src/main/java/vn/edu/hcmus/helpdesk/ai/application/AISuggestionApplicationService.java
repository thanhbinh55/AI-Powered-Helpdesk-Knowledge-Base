package vn.edu.hcmus.helpdesk.ai.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestion;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionFeedbackRating;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionStatus;
import vn.edu.hcmus.helpdesk.ai.infrastructure.AISuggestionFeedbackRepository;
import vn.edu.hcmus.helpdesk.ai.infrastructure.AISuggestionRepository;
import vn.edu.hcmus.helpdesk.ai.infrastructure.LLMChatProviderPort;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionCommandPort;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionDto;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionFeedbackDto;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;
import vn.edu.hcmus.helpdesk.knowledge.port.KnowledgeRetriever;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketStatus;
import vn.edu.hcmus.helpdesk.ticket.port.TicketContext;
import vn.edu.hcmus.helpdesk.ticket.port.TicketContextProvider;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.edu.hcmus.helpdesk.common.ai.PromptRedactor.hasUnmaskedText;
import static vn.edu.hcmus.helpdesk.common.ai.PromptRedactor.redact;

/**
 * RAG Copilot (Template 2 Section 3.3.4). generateSuggestion keeps the network call outside any DB transaction:
 * short read -> retrieve -> LLM -> verify citations -> short write that re-checks access, ticket version and
 * that every cited chunk is still published.
 */
@Service
public class AISuggestionApplicationService implements AISuggestionCommandPort {
    static final String INVALID_OUTPUT = "AI_INVALID_OUTPUT";
    static final String INVALID_CITATION = "AI_INVALID_CITATION";
    static final String SOURCE_UNAVAILABLE = "AI_SOURCE_UNAVAILABLE";
    private static final int REPLY_LIMIT = 3000;
    private static final int RECENT_MESSAGES = 6;
    // Must match the query limit enforced by KnowledgeApplicationService.searchPublished.
    private static final int SEARCH_QUERY_LIMIT = 4000;
    private static final int DB_TX_TIMEOUT_SECONDS = 2;
    private static final Pattern CITATION_MARK = Pattern.compile("\\[(\\d{1,3})]");

    private final TicketContextProvider tickets;
    private final UserPrincipalPort principals;
    private final KnowledgeRetriever knowledge;
    private final LLMChatProviderPort llm;
    private final AISuggestionRepository suggestions;
    private final AISuggestionFeedbackRepository feedback;
    private final TransactionTemplate tx;
    private final int topK;
    private final double minSimilarity;
    private final Duration providerTimeout;
    private final Semaphore slots;
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();
    private final int requestsPerMinute;
    private final Map<UUID, ArrayDeque<Long>> recentRequests = new HashMap<>();

    // shortcut: @Lazy lets main boot before Ticket and Knowledge register these ports; Copilot calls fail until
    // then. Remove it after both providers are merged so a missing bean fails at startup again.
    public AISuggestionApplicationService(@Lazy TicketContextProvider tickets, @Lazy KnowledgeRetriever knowledge,
                                          LLMChatProviderPort llm, AISuggestionRepository suggestions,
                                          AISuggestionFeedbackRepository feedback, UserPrincipalPort principals,
                                          PlatformTransactionManager transactions,
                                          @Value("${app.ai.top-k:5}") int topK,
                                          @Value("${app.ai.min-similarity:0.72}") double minSimilarity,
                                          @Value("${app.ai.provider-timeout:12s}") Duration providerTimeout,
                                          @Value("${app.ai.concurrency:4}") int concurrency,
                                          @Value("${app.ai.requests-per-minute:5}") int requestsPerMinute) {
        if (topK < 1 || topK > 20 || !(minSimilarity >= 0 && minSimilarity <= 1)
                || concurrency < 1 || requestsPerMinute < 1) {
            throw new IllegalArgumentException(
                    "app.ai.top-k must be 1..20, app.ai.min-similarity 0..1, concurrency and requests-per-minute >= 1");
        }
        this.tickets = tickets;
        this.principals = principals;
        this.knowledge = knowledge;
        this.llm = llm;
        this.suggestions = suggestions;
        this.feedback = feedback;
        this.tx = new TransactionTemplate(transactions);
        this.tx.setTimeout(DB_TX_TIMEOUT_SECONDS);
        this.topK = topK;
        this.minSimilarity = minSimilarity;
        this.providerTimeout = providerTimeout;
        this.slots = new Semaphore(concurrency);
        this.requestsPerMinute = requestsPerMinute;
    }

    @Transactional(propagation = Propagation.NEVER)
    public AISuggestionDto generateSuggestion(ActorPrincipal actor, UUID ticketId) {
        requireStaff(actor);
        // FR-AI-09: cap concurrent generations globally and per agent, plus requests per agent per minute.
        UUID agentId = actor.userId();
        if (!inFlight.add(agentId)) throw failure(ErrorCode.AI_RATE_LIMITED.name());
        if (!slots.tryAcquire()) {
            inFlight.remove(agentId);
            throw failure(ErrorCode.AI_RATE_LIMITED.name());
        }
        try {
            return generate(actor, ticketId);
        } finally {
            slots.release();
            inFlight.remove(agentId);
        }
    }

    private AISuggestionDto generate(ActorPrincipal actor, UUID ticketId) {
        long start = System.nanoTime();
        TicketContext context = tx.execute(status -> tickets.getForSuggestion(ticketId, actor));
        requireOpen(context);
        requireQuota(actor.userId());

        Outcome outcome = draft(actor, context, start + providerTimeout.toNanos());

        AISuggestionDto saved = tx.execute(status -> {
            ActorPrincipal currentActor = principals.loadActiveActor(actor.userId());
            requireStaff(currentActor);
            tickets.lockTicket(ticketId, currentActor);
            TicketContext current = tickets.getForSuggestion(ticketId, currentActor);
            requireOpen(current);
            Outcome result = outcome;
            // FR-AI-08: a draft for an outdated conversation is still kept in history, as FAILED.
            if (current.version() != context.version()) {
                result = Outcome.failed(ErrorCode.TICKET_VERSION_CONFLICT.name());
            } else if (result.status() == AISuggestionStatus.GENERATED && !knowledge.areChunksStillPublishable(
                    result.cited().stream().map(RetrievedChunk::chunkId).toList())) {
                result = Outcome.failed(SOURCE_UNAVAILABLE);
            }
            int latencyMs = (int) TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            var entity = result.toEntity(ticketId, actor.userId(), latencyMs, Instant.now());
            entity.recordTicketVersion(context.version());
            return toDtoWithRequester(suggestions.save(entity));
        });
        if (saved.status() == AISuggestionStatus.FAILED) throw failure(saved.errorCode());
        return saved;
    }

    // Bounded like the generate transactions so lock waits cannot exhaust the connection pool.
    @Transactional(readOnly = true, timeout = DB_TX_TIMEOUT_SECONDS)
    public List<AISuggestionDto> listHistory(ActorPrincipal actor, UUID ticketId) {
        requireStaff(actor);
        tickets.getForSuggestion(ticketId, actor);
        // shortcut: return the latest 50 suggestions, add pagination if agents need older history.
        var history = suggestions.findTop50ByTicketIdOrderByCreatedAtDescIdDesc(ticketId);
        if (history.isEmpty()) return List.of();
        var ids = history.stream().map(AISuggestion::getRequestedBy).distinct().toList();
        Map<UUID, String> names = new HashMap<>();
        for (var requester : suggestions.findRequesterNames(ids)) {
            names.put(requester.getId(), requester.getFullName());
        }
        Map<UUID, AISuggestionFeedbackRating> ratings = new HashMap<>();
        if (actor.isAgent()) {
            var suggestionIds = history.stream().map(AISuggestion::getId).toList();
            for (var item : feedback.findBySuggestionIdInAndAgentId(suggestionIds, actor.userId())) {
                ratings.put(item.getSuggestionId(), item.getRating());
            }
        }
        return history.stream().map(s -> s.toDto(names.get(s.getRequestedBy()), ratings.get(s.getId()))).toList();
    }

    @Transactional(timeout = DB_TX_TIMEOUT_SECONDS)
    public AISuggestionFeedbackDto submitFeedback(ActorPrincipal actor, UUID ticketId, UUID suggestionId,
                                                   AISuggestionFeedbackRating rating) {
        requireAuthenticated(actor);
        ActorPrincipal current = principals.loadActiveActor(actor.userId());
        if (!current.isAgent()) {
            throw AppException.forbidden(ErrorCode.FORBIDDEN, "Chỉ nhân viên hỗ trợ được đánh giá gợi ý.");
        }
        // Feedback remains available after resolution or closure, independently of reply permissions.
        TicketContext context = tickets.getForSuggestion(ticketId, current);
        if (!current.userId().equals(context.assignedAgentId())) {
            throw AppException.forbidden(ErrorCode.FORBIDDEN, "Bạn không được phân công phiếu này.");
        }
        var suggestion = suggestions.findByIdAndTicketId(suggestionId, ticketId)
                .orElseThrow(AISuggestionApplicationService::notFound);
        if (suggestion.getStatus() != AISuggestionStatus.GENERATED && suggestion.getStatus() != AISuggestionStatus.APPLIED) {
            throw AppException.conflict(ErrorCode.SUGGESTION_NOT_APPLICABLE, "Không thể đánh giá gợi ý này.");
        }
        feedback.upsert(UUID.randomUUID(), suggestionId, current.userId(), rating.name());
        var saved = feedback.findBySuggestionIdAndAgentId(suggestionId, current.userId()).orElseThrow();
        return new AISuggestionFeedbackDto(suggestionId, saved.getRating(), saved.getCreatedAt(), saved.getUpdatedAt());
    }

    @Transactional(readOnly = true, timeout = DB_TX_TIMEOUT_SECONDS)
    public String findCitationOrigin(ActorPrincipal actor, UUID ticketId, UUID suggestionId, UUID chunkId) {
        requireStaff(actor);
        tickets.getForSuggestion(ticketId, actor);
        var suggestion = suggestions.findByIdAndTicketId(suggestionId, ticketId)
                .orElseThrow(AISuggestionApplicationService::notFound);
        if (suggestion.getSources().stream().noneMatch(source -> source.getChunkId().equals(chunkId))) {
            throw AppException.notFound("Không tìm thấy nguồn trích dẫn");
        }
        return knowledge.findCitationOrigin(chunkId).orElse(null);
    }

    /** Step 2 of the apply workflow; the caller has already locked the ticket in the same transaction. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AISuggestionDto lockGenerated(UUID suggestionId, UUID ticketId, long ticketVersion) {
        AISuggestion suggestion = suggestions.findByIdAndTicketIdForUpdate(suggestionId, ticketId)
                .orElseThrow(AISuggestionApplicationService::notFound);
        suggestion.requireGenerated();
        if (!java.util.Objects.equals(suggestion.getTicketVersion(), ticketVersion)) {
            throw failure(ErrorCode.TICKET_VERSION_CONFLICT.name());
        }
        var sources = suggestion.getSources().stream().map(source -> source.getChunkId()).toList();
        if (!knowledge.areChunksStillPublishable(sources)) throw failure(SOURCE_UNAVAILABLE);
        return suggestion.toDto(null);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void markApplied(UUID suggestionId, Instant now) {
        suggestions.findById(suggestionId).orElseThrow(AISuggestionApplicationService::notFound).markApplied(now);
    }

    @Override
    @Transactional(timeout = DB_TX_TIMEOUT_SECONDS)
    public AISuggestionDto discard(UUID suggestionId, ActorPrincipal actor) {
        requireStaff(actor);
        UUID ticketId = suggestions.findTicketIdById(suggestionId).orElseThrow(AISuggestionApplicationService::notFound);
        // Same lock order as apply (ticket, then suggestion); access is rechecked under the ticket lock.
        tickets.lockTicket(ticketId, actor);
        requireOpen(tickets.getForSuggestion(ticketId, actor));
        AISuggestion suggestion = suggestions.findByIdAndTicketIdForUpdate(suggestionId, ticketId)
                .orElseThrow(AISuggestionApplicationService::notFound);
        suggestion.markDiscarded();
        return toDtoWithRequester(suggestion);
    }

    private AISuggestionDto toDtoWithRequester(AISuggestion suggestion) {
        String name = suggestions.findRequesterNames(Set.of(suggestion.getRequestedBy())).stream()
                .map(AISuggestionRepository.RequesterName::getFullName).findFirst().orElse(null);
        return suggestion.toDto(name);
    }

    private Outcome draft(ActorPrincipal actor, TicketContext context, long deadline) {
        var messages = context.publicMessages();
        String subject = redact(context.subject(), 150);
        var recentMessages = messages.subList(Math.max(0, messages.size() - RECENT_MESSAGES), messages.size());
        List<String> recent = recentMessages.stream().map(message -> redact(message.body(), 1200)).toList();
        String threadQuery = subject + "\n" + String.join("\n", recent.stream().distinct().toList());
        String issueQuery = subject + "\n" + (messages.isEmpty() ? "" : redact(messages.getFirst().body(), 1200));
        try {
            var evidence = retrieve(threadQuery, actor);
            if (evidence.isEmpty() && !issueQuery.equals(threadQuery)) evidence = retrieve(issueQuery, actor);
            if (evidence.isEmpty()) return Outcome.insufficient();

            var promptMessages = new ArrayList<String>(recent.size());
            for (int i = 0; i < recent.size(); i++) {
                String role = recentMessages.get(i).authorRole() == UserRole.CUSTOMER ? "Khách hàng: " : "Nhân viên: ";
                promptMessages.add(role + recent.get(i));
            }
            var draft = llm.generateDraft(new LLMChatProviderPort.Input(subject, promptMessages,
                    List.copyOf(evidence.values())), timeLeft(deadline));
            timeLeft(deadline);
            if (draft == null || draft.citedChunkIds() == null) return Outcome.failed(INVALID_OUTPUT);
            String raw = draft.answer();
            if (raw == null && draft.citedChunkIds().isEmpty()) return Outcome.insufficient();
            if (raw == null || raw.isBlank() || raw.length() > REPLY_LIMIT || raw.indexOf('\0') >= 0
                    || !StandardCharsets.UTF_8.newEncoder().canEncode(raw) || draft.citedChunkIds().isEmpty()) {
                return Outcome.failed(INVALID_OUTPUT);
            }
            // Every cited id must come from this retrieval: blocks invented or injected sources.
            var cited = new LinkedHashSet<RetrievedChunk>();
            for (String id : draft.citedChunkIds()) {
                RetrievedChunk source = evidence.get(id);
                if (source == null || !cited.add(source)) return Outcome.failed(INVALID_CITATION);
            }
            // FR-AI-05: every [n] in the text must point at one of the cited sources.
            Matcher marks = CITATION_MARK.matcher(raw);
            while (marks.find()) {
                int n = Integer.parseInt(marks.group(1));
                if (n < 1 || n > cited.size()) return Outcome.failed(INVALID_CITATION);
            }
            String answer = redact(raw, REPLY_LIMIT);
            if (!hasUnmaskedText(answer)) return Outcome.insufficient();
            return new Outcome(AISuggestionStatus.GENERATED, answer, draft.modelName(), List.copyOf(cited), null);
        } catch (AppException ex) {
            return switch (ex.getErrorCode()) {
                case AI_RATE_LIMITED, AI_PROVIDER_TIMEOUT, AI_PROVIDER_ERROR -> Outcome.failed(ex.getErrorCode().name());
                default -> throw ex;
            };
        }
    }

    private Map<String, RetrievedChunk> retrieve(String query, ActorPrincipal actor) {
        var evidence = new LinkedHashMap<String, RetrievedChunk>();
        if (query.length() > SEARCH_QUERY_LIMIT) {
            int end = Character.isHighSurrogate(query.charAt(SEARCH_QUERY_LIMIT - 1)) ? SEARCH_QUERY_LIMIT - 1 : SEARCH_QUERY_LIMIT;
            query = query.substring(0, end);
        }
        for (RetrievedChunk chunk : knowledge.search(query, actor, topK, minSimilarity)) {
            if (evidence.size() == topK) break;
            if (chunk.chunkId() == null || chunk.documentTitle() == null || chunk.documentTitle().isBlank()
                    || chunk.content() == null || chunk.content().isBlank()
                    || !(Double.isFinite(chunk.similarityScore()) && chunk.similarityScore() >= minSimilarity)) continue;
            String excerpt = redact(chunk.content(), 1800);
            if (!hasUnmaskedText(excerpt)) continue;
            evidence.putIfAbsent(chunk.chunkId().toString(), new RetrievedChunk(chunk.chunkId(), chunk.documentId(),
                    redact(chunk.documentTitle(), 200), chunk.chunkIndex(), chunk.pageNumber(), excerpt,
                    chunk.similarityScore()));
        }
        return evidence;
    }

    private synchronized void requireQuota(UUID userId) {
        long now = System.nanoTime();
        long minute = TimeUnit.MINUTES.toNanos(1);
        // shortcut: process-local quota, use a shared counter if the MVP runs on several replicas.
        recentRequests.values().removeIf(requests -> {
            while (!requests.isEmpty() && now - requests.getFirst() >= minute) requests.removeFirst();
            return requests.isEmpty();
        });
        var requests = recentRequests.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        if (requests.size() >= requestsPerMinute) throw failure(ErrorCode.AI_RATE_LIMITED.name());
        requests.addLast(now);
    }

    private static Duration timeLeft(long deadline) {
        long nanosLeft = deadline - System.nanoTime();
        if (nanosLeft <= 0) throw failure(ErrorCode.AI_PROVIDER_TIMEOUT.name());
        return Duration.ofNanos(nanosLeft);
    }

    private static void requireAuthenticated(ActorPrincipal actor) {
        if (actor == null || actor.userId() == null) {
            throw AppException.unauthorized(ErrorCode.UNAUTHORIZED, "Yêu cầu đăng nhập hợp lệ.");
        }
    }

    private static void requireStaff(ActorPrincipal actor) {
        requireAuthenticated(actor);
        if (!actor.enabled()) throw AppException.forbidden(ErrorCode.ACCOUNT_DISABLED, "Tài khoản đã bị vô hiệu hóa.");
        if (!actor.isAgent() && !actor.isAdmin()) {
            throw AppException.forbidden(ErrorCode.FORBIDDEN, "Chỉ nhân viên hỗ trợ được dùng Trợ lý AI.");
        }
    }

    private static void requireOpen(TicketContext context) {
        if (context.status() == TicketStatus.CLOSED) {
            throw AppException.conflict(ErrorCode.INVALID_TICKET_TRANSITION, "Phiếu đã đóng.");
        }
        if (context.status() == TicketStatus.RESOLVED) {
            throw AppException.conflict(ErrorCode.INVALID_TICKET_TRANSITION, "Phiếu đã ngừng nhận tin nhắn.");
        }
    }

    private static AppException notFound() {
        return AppException.notFound("Không tìm thấy gợi ý AI.");
    }

    static AppException failure(String reason) {
        return switch (reason) {
            case "AI_RATE_LIMITED" -> new AppException(ErrorCode.AI_RATE_LIMITED,
                    "Trợ lý AI đang bận. Vui lòng thử lại sau ít phút.", HttpStatus.TOO_MANY_REQUESTS);
            case "AI_PROVIDER_TIMEOUT" -> new AppException(ErrorCode.AI_PROVIDER_TIMEOUT,
                    "Trợ lý AI phản hồi quá thời gian cho phép. Vui lòng thử lại.", HttpStatus.GATEWAY_TIMEOUT);
            case SOURCE_UNAVAILABLE -> AppException.conflict(ErrorCode.CONFLICT,
                    "Nguồn trích dẫn vừa thay đổi. Vui lòng tạo lại gợi ý.");
            case "TICKET_VERSION_CONFLICT" -> AppException.conflict(ErrorCode.TICKET_VERSION_CONFLICT,
                    "Phiếu vừa thay đổi. Vui lòng tải lại hội thoại rồi tạo gợi ý mới.");
            default -> new AppException(ErrorCode.AI_PROVIDER_ERROR,
                    "Trợ lý AI chưa tạo được gợi ý hợp lệ. Vui lòng thử lại hoặc tự soạn phản hồi.",
                    HttpStatus.BAD_GATEWAY);
        };
    }

    private record Outcome(AISuggestionStatus status, String answer, String modelName, List<RetrievedChunk> cited,
                           String failure) {
        static Outcome insufficient() {
            return new Outcome(AISuggestionStatus.INSUFFICIENT_EVIDENCE, null, null, List.of(), null);
        }

        static Outcome failed(String reason) {
            return new Outcome(AISuggestionStatus.FAILED, null, null, List.of(), reason);
        }

        AISuggestion toEntity(UUID ticketId, UUID requestedBy, int latencyMs, Instant now) {
            String prompt = LLMChatProviderPort.PROMPT_VERSION;
            return switch (status) {
                case GENERATED -> AISuggestion.generated(ticketId, requestedBy, answer, modelName, prompt, latencyMs,
                        now, cited);
                case INSUFFICIENT_EVIDENCE -> AISuggestion.insufficientEvidence(ticketId, requestedBy, prompt,
                        latencyMs, now);
                default -> AISuggestion.failed(ticketId, requestedBy, prompt, latencyMs, failure, now);
            };
        }
    }
}
