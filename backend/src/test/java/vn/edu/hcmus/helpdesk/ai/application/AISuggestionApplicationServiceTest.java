package vn.edu.hcmus.helpdesk.ai.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestion;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionFeedback;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionStatus;
import vn.edu.hcmus.helpdesk.ai.infrastructure.AISuggestionFeedbackRepository;
import vn.edu.hcmus.helpdesk.ai.infrastructure.AISuggestionRepository;
import vn.edu.hcmus.helpdesk.ai.infrastructure.LLMChatProviderPort;
import vn.edu.hcmus.helpdesk.ai.infrastructure.MockLLMProviderAdapter;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionDto;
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

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static vn.edu.hcmus.helpdesk.ai.domain.AISuggestionFeedbackRating.HELPFUL;
import static vn.edu.hcmus.helpdesk.ai.domain.AISuggestionFeedbackRating.NOT_HELPFUL;

/** Test IDs follow SRS Section 14.2 (TC-AI-*) and reports/testing/TEST_CASE_CATALOG.md (RPT-*). */
class AISuggestionApplicationServiceTest {
    private static final double MIN_SIMILARITY = 0.72;
    private final UUID ticketId = UUID.randomUUID();
    private final ActorPrincipal agent = new ActorPrincipal(UUID.randomUUID(), "agent@clarune.local", UserRole.AGENT, true);
    private final TicketContextProvider tickets = mock(TicketContextProvider.class);
    private final UserPrincipalPort principals = mock(UserPrincipalPort.class);
    private final KnowledgeRetriever knowledge = mock(KnowledgeRetriever.class);
    private final AISuggestionFeedbackRepository feedback = mock(AISuggestionFeedbackRepository.class);
    private final AISuggestionRepository repository = mock(AISuggestionRepository.class);
    private final RetrievedChunk warranty = chunk("Chính sách bảo hành tivi", "Tivi được bảo hành 24 tháng tại nhà.", 0.91);
    private final RetrievedChunk returns = chunk("Chính sách đổi trả", "Đổi mới trong 30 ngày nếu lỗi do nhà sản xuất.", 0.84);

    @BeforeEach
    void setUp() {
        when(principals.loadActiveActor(agent.userId())).thenReturn(agent);
        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(context(TicketStatus.IN_PROGRESS, 3,
                "Tivi không lên nguồn, số điện thoại của tôi là 0901234567"));
        when(knowledge.areChunksStillPublishable(any())).thenReturn(true);
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @ParameterizedTest
    @EnumSource(value = AISuggestionStatus.class, names = {"GENERATED", "APPLIED"})
    void assignedAgentCanRateRepeatAndChangeEvenAfterResolutionAndClosure(AISuggestionStatus status) {
        var service = service(new MockLLMProviderAdapter());
        UUID id = UUID.randomUUID();
        var suggestion = mock(AISuggestion.class);
        when(suggestion.getStatus()).thenReturn(status);
        when(repository.findByIdAndTicketId(id, ticketId)).thenReturn(Optional.of(suggestion));
        var saved = mock(AISuggestionFeedback.class);
        when(saved.getRating()).thenReturn(HELPFUL, HELPFUL, NOT_HELPFUL);
        when(feedback.findBySuggestionIdAndAgentId(id, agent.userId())).thenReturn(Optional.of(saved));

        assertThat(service.submitFeedback(agent, ticketId, id, HELPFUL).rating()).isEqualTo(HELPFUL);
        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(context(TicketStatus.RESOLVED, 4, "OK"));
        assertThat(service.submitFeedback(agent, ticketId, id, HELPFUL).rating()).isEqualTo(HELPFUL);
        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(context(TicketStatus.CLOSED, 5, "OK"));
        assertThat(service.submitFeedback(agent, ticketId, id, NOT_HELPFUL).rating()).isEqualTo(NOT_HELPFUL);
        verify(feedback, times(2)).upsert(any(), eq(id), eq(agent.userId()), eq("HELPFUL"));
        verify(feedback).upsert(any(), eq(id), eq(agent.userId()), eq("NOT_HELPFUL"));
        verify(tickets, never()).appendSuggestionReply(any(), any(), any(), any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "CUSTOMER"})
    void feedbackChecksCurrentRoleEvenWhenTokenSaysAgent(UserRole role) {
        var current = new ActorPrincipal(agent.userId(), agent.email(), role, true);
        when(principals.loadActiveActor(agent.userId())).thenReturn(current);
        assertError(() -> service(new MockLLMProviderAdapter()).submitFeedback(agent, ticketId, UUID.randomUUID(), HELPFUL),
                ErrorCode.FORBIDDEN);
        verifyNoInteractions(tickets, feedback);
    }

    @Test
    void feedbackRejectsMissingOrDisabledActor() {
        var service = service(new MockLLMProviderAdapter());
        when(principals.loadActiveActor(agent.userId())).thenThrow(AppException.forbidden(ErrorCode.ACCOUNT_DISABLED, ""));
        assertError(() -> service.submitFeedback(null, ticketId, UUID.randomUUID(), HELPFUL), ErrorCode.UNAUTHORIZED);
        assertError(() -> service.submitFeedback(agent, ticketId, UUID.randomUUID(), HELPFUL), ErrorCode.ACCOUNT_DISABLED);
        verifyNoInteractions(tickets, feedback);
    }

    @Test
    void feedbackRejectsWrongTicketOrAssignment() {
        var service = service(new MockLLMProviderAdapter());
        UUID id = UUID.randomUUID();
        assertError(() -> service.submitFeedback(agent, ticketId, id, HELPFUL), ErrorCode.RESOURCE_NOT_FOUND);
        verify(repository).findByIdAndTicketId(id, ticketId);
        var other = new ActorPrincipal(UUID.randomUUID(), "other@example.test", UserRole.AGENT, true);
        when(principals.loadActiveActor(other.userId())).thenReturn(other);
        when(tickets.getForSuggestion(ticketId, other)).thenReturn(context(TicketStatus.IN_PROGRESS, 3, "OK"));
        assertError(() -> service.submitFeedback(other, ticketId, id, HELPFUL), ErrorCode.FORBIDDEN);
        verifyNoInteractions(feedback);
    }

    @ParameterizedTest
    @EnumSource(value = AISuggestionStatus.class, names = {"FAILED", "INSUFFICIENT_EVIDENCE", "DISCARDED"})
    void feedbackRejectsIneligibleStatus(AISuggestionStatus status) {
        UUID id = UUID.randomUUID();
        var suggestion = mock(AISuggestion.class);
        when(suggestion.getStatus()).thenReturn(status);
        when(repository.findByIdAndTicketId(id, ticketId)).thenReturn(Optional.of(suggestion));
        assertError(() -> service(new MockLLMProviderAdapter()).submitFeedback(agent, ticketId, id, HELPFUL),
                ErrorCode.SUGGESTION_NOT_APPLICABLE);
        verifyNoInteractions(feedback);
    }

    /** TC-AI-01 (draft cites the retrieved source ids) and TC-AI-06 (generating never posts a message). */
    @Test
    void tcAi01And06DraftCitesRetrievedSourcesWithoutTouchingTheConversation() {
        when(knowledge.search(anyString(), eq(agent), eq(5), eq(MIN_SIMILARITY))).thenReturn(List.of(warranty, returns));

        AISuggestionDto dto = service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId);

        assertThat(dto.status()).isEqualTo(AISuggestionStatus.GENERATED);
        assertThat(dto.suggestedText()).contains("[1]", "[2]", "24 tháng");
        assertThat(dto.modelName()).isEqualTo(MockLLMProviderAdapter.MODEL_NAME);
        assertThat(dto.citations()).extracting(AISuggestionDto.CitationDto::chunkId,
                        AISuggestionDto.CitationDto::citationOrder, AISuggestionDto.CitationDto::documentTitle)
                .containsExactly(tuple(warranty.chunkId(), 1, warranty.documentTitle()),
                        tuple(returns.chunkId(), 2, returns.documentTitle()));
        verify(tickets, never()).appendSuggestionReply(any(), any(), any(), any(), any());
        InOrder order = inOrder(tickets, repository);
        order.verify(tickets).getForSuggestion(ticketId, agent);
        order.verify(tickets).lockTicket(ticketId, agent);
        order.verify(tickets).getForSuggestion(ticketId, agent);
        order.verify(repository).save(any(AISuggestion.class));
    }

    /** FR-AI-02: only public messages from TicketContext, with PII masked, reach retrieval and the model. */
    @Test
    void frAi02OnlyRedactedPublicMessagesReachRetrievalAndTheModel() {
        var customerId = UUID.randomUUID();
        var customerMessage = new TicketContext.PublicMessageItem(UUID.randomUUID(), customerId, UserRole.CUSTOMER,
                "Tivi không lên nguồn, số điện thoại của tôi là 0901234567", Instant.EPOCH);
        var agentMessage = new TicketContext.PublicMessageItem(UUID.randomUUID(), agent.userId(), UserRole.AGENT,
                "Bạn vui lòng kiểm tra dây nguồn.", Instant.EPOCH.plusSeconds(1));
        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(new TicketContext(ticketId, "TK-0001",
                "Tivi Sony không lên nguồn", TicketStatus.IN_PROGRESS, customerId, agent.userId(), 3,
                List.of(customerMessage, agentMessage)));
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
        when(llm.generateDraft(any(), any())).thenReturn(
                new LLMChatProviderPort.Draft("Tivi được bảo hành 24 tháng [1].", List.of(warranty.chunkId().toString()), "m"));

        service(llm).generateSuggestion(agent, ticketId);

        var input = ArgumentCaptor.forClass(LLMChatProviderPort.Input.class);
        verify(llm).generateDraft(input.capture(), any());
        assertThat(input.getValue().messages()).containsExactly(
                "Khách hàng: Tivi không lên nguồn, [đã ẩn]", "Nhân viên: Bạn vui lòng kiểm tra dây nguồn.");
        var query = ArgumentCaptor.forClass(String.class);
        verify(knowledge).search(query.capture(), eq(agent), anyInt(), anyDouble());
        assertThat(query.getValue()).doesNotContain("0901234567", "Khách hàng:", "Nhân viên:");
    }

    /** Six long customer messages must not push the retrieval query past the Knowledge 4000-character limit. */
    @Test
    void longConversationIsTrimmedToTheKnowledgeQueryLimit() {
        var messages = IntStream.range(0, 6).mapToObj(i -> new TicketContext.PublicMessageItem(UUID.randomUUID(),
                UUID.randomUUID(), UserRole.CUSTOMER, (i + " Tivi không lên nguồn ").repeat(60),
                Instant.parse("2026-12-01T08:00:00Z").plusSeconds(i))).toList();
        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(new TicketContext(ticketId, "TK-0001",
                "Tivi Sony không lên nguồn", TicketStatus.IN_PROGRESS, UUID.randomUUID(), agent.userId(), 3, messages));
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));

        AISuggestionDto dto = service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId);

        assertThat(dto.status()).isEqualTo(AISuggestionStatus.GENERATED);
        var query = ArgumentCaptor.forClass(String.class);
        verify(knowledge).search(query.capture(), eq(agent), anyInt(), anyDouble());
        assertThat(query.getValue()).hasSizeLessThanOrEqualTo(4000).startsWith("Tivi Sony không lên nguồn");
    }

    @Test
    void tcAi02NoChunkAboveThresholdAbstainsWithoutCallingTheModel() {
        RetrievedChunk weak = chunk("Hướng dẫn chung", "Nội dung ít liên quan.", 0.40);
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(weak));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);

        AISuggestionDto dto = service(llm).generateSuggestion(agent, ticketId);

        assertThat(dto.status()).isEqualTo(AISuggestionStatus.INSUFFICIENT_EVIDENCE);
        assertThat(dto.suggestedText()).isNull();
        assertThat(dto.modelName()).isNull();
        assertThat(dto.citations()).isEmpty();
        verifyNoInteractions(llm);
    }

    @Test
    void tcAi02EvidenceThatIsOnlySecretsAbstainsWithoutCallingTheModel() {
        RetrievedChunk secret = chunk("Cài đặt thiết bị", "Mật khẩu mặc định: synthetic-placeholder", 0.95);
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(secret));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);

        assertThat(service(llm).generateSuggestion(agent, ticketId).status())
                .isEqualTo(AISuggestionStatus.INSUFFICIENT_EVIDENCE);
        verifyNoInteractions(llm);
    }

    @Test
    void exactMatchJustAboveOneFromFloatingPointIsKept() {
        RetrievedChunk exact = chunk("Chính sách bảo hành tivi", "Tivi được bảo hành 24 tháng tại nhà.", 1.0000001);
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(exact));

        assertThat(service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId).status())
                .isEqualTo(AISuggestionStatus.GENERATED);
    }

    @Test
    void tcAi03CitationOutsideRetrievedSetIsRejectedAndRecordedAsFailed() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
        when(llm.generateDraft(any(), any())).thenReturn(new LLMChatProviderPort.Draft(
                "Được hoàn tiền 100% trong 90 ngày [1].", List.of(UUID.randomUUID().toString()), "m"));

        assertError(() -> service(llm).generateSuggestion(agent, ticketId), ErrorCode.AI_PROVIDER_ERROR);

        AISuggestion saved = savedSuggestion();
        assertThat(saved.getStatus()).isEqualTo(AISuggestionStatus.FAILED);
        assertThat(saved.getErrorCode()).isEqualTo(AISuggestionApplicationService.INVALID_CITATION);
        assertThat(saved.getSuggestedText()).isNull();
        assertThat(saved.getSources()).isEmpty();
    }

    /** TC-AI-03 / FR-AI-05: a [n] marker with no matching cited source is a fabricated citation. */
    @Test
    void tcAi03CitationMarkerBeyondTheCitedSourcesIsRejected() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
        when(llm.generateDraft(any(), any())).thenReturn(new LLMChatProviderPort.Draft(
                "Bảo hành 24 tháng [1] và hoàn tiền 100% [2].", List.of(warranty.chunkId().toString()), "m"));

        assertError(() -> service(llm).generateSuggestion(agent, ticketId), ErrorCode.AI_PROVIDER_ERROR);
        assertThat(savedSuggestion().getErrorCode()).isEqualTo(AISuggestionApplicationService.INVALID_CITATION);
    }

    /** Crawled policies often keep footnote marks; the mock draft must not turn them into dangling citations. */
    @Test
    void mockDraftQuotingASourceFootnoteStillGenerates() {
        RetrievedChunk footnoted = chunk("Chính sách bảo hành tivi", "Bảo hành 24 tháng theo điều khoản [3].", 0.9);
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(footnoted));

        AISuggestionDto dto = service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId);

        assertThat(dto.status()).isEqualTo(AISuggestionStatus.GENERATED);
        assertThat(dto.suggestedText()).doesNotContain("[3]").contains("[1]");
    }

    /** TC-AI-05: a provider timeout is reported as AI_PROVIDER_TIMEOUT and kept in history; no ticket write. */
    @Test
    void tcAi05ProviderTimeoutIsReportedAndRecorded() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        LLMChatProviderPort slow = mock(LLMChatProviderPort.class);
        when(slow.generateDraft(any(), any())).thenAnswer(call -> {
            Thread.sleep(80);
            return new LLMChatProviderPort.Draft("Trễ [1].", List.of(warranty.chunkId().toString()), "m");
        });

        assertError(() -> service(slow, Duration.ofMillis(20), 5).generateSuggestion(agent, ticketId),
                ErrorCode.AI_PROVIDER_TIMEOUT);

        AISuggestion saved = savedSuggestion();
        assertThat(saved.getStatus()).isEqualTo(AISuggestionStatus.FAILED);
        assertThat(saved.getErrorCode()).isEqualTo(ErrorCode.AI_PROVIDER_TIMEOUT.name());
        verify(tickets, never()).appendSuggestionReply(any(), any(), any(), any(), any());
    }

    /** MVP_CONTRACTS Section 9: a source archived while the model runs is not saved as a citation. */
    @Test
    void sourceArchivedWhileDraftingIsNotSaved() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        when(knowledge.areChunksStillPublishable(List.of(warranty.chunkId()))).thenReturn(false);

        assertError(() -> service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId), ErrorCode.CONFLICT);
        assertThat(savedSuggestion().getErrorCode()).isEqualTo(AISuggestionApplicationService.SOURCE_UNAVAILABLE);
    }

    /** FR-AI-08: the attempt is kept in history as FAILED, and the agent is told to reload the conversation. */
    @Test
    void ticketChangedWhileDraftingIsAVersionConflict() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(
                context(TicketStatus.IN_PROGRESS, 3, "Tivi không lên nguồn"),
                context(TicketStatus.IN_PROGRESS, 4, "Tivi không lên nguồn"));

        assertError(() -> service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId),
                ErrorCode.TICKET_VERSION_CONFLICT);
        AISuggestion saved = savedSuggestion();
        assertThat(saved.getStatus()).isEqualTo(AISuggestionStatus.FAILED);
        assertThat(saved.getErrorCode()).isEqualTo(ErrorCode.TICKET_VERSION_CONFLICT.name());
        assertThat(saved.getSources()).isEmpty();
    }

    @Test
    void ticketClosedWhileDraftingSavesNothing() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
        when(llm.generateDraft(any(), any())).thenReturn(
                new LLMChatProviderPort.Draft("Bảo hành [1].", List.of(warranty.chunkId().toString()), "m"));
        when(tickets.lockTicket(ticketId, agent)).thenThrow(
                AppException.conflict(ErrorCode.INVALID_TICKET_TRANSITION, "Phiếu đã ngừng nhận tin nhắn."));

        assertError(() -> service(llm).generateSuggestion(agent, ticketId), ErrorCode.INVALID_TICKET_TRANSITION);

        InOrder order = inOrder(tickets, llm);
        order.verify(tickets).getForSuggestion(ticketId, agent);
        order.verify(llm).generateDraft(any(), any());
        order.verify(tickets).lockTicket(ticketId, agent);
        verify(repository, never()).save(any());
    }

    /** FR-AI-09: an agent gets AI_RATE_LIMITED after the per-minute quota; the model is not called again. */
    @Test
    void frAi09RateLimitsRequestsPerAgent() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
        when(llm.generateDraft(any(), any())).thenReturn(
                new LLMChatProviderPort.Draft("Bảo hành 24 tháng [1].", List.of(warranty.chunkId().toString()), "m"));
        var service = service(llm, Duration.ofSeconds(5), 2);

        service.generateSuggestion(agent, ticketId);
        service.generateSuggestion(agent, ticketId);
        assertError(() -> service.generateSuggestion(agent, ticketId), ErrorCode.AI_RATE_LIMITED);
        verify(llm, times(2)).generateDraft(any(), any());
    }

    /** RPT-GENERATE-05: when the ticket port denies access, nothing is retrieved or sent to the model. */
    @Test
    void accessDeniedByTicketPortStopsBeforeRetrieval() {
        when(tickets.getForSuggestion(ticketId, agent)).thenThrow(AppException.notFound("Không tìm thấy phiếu."));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);

        assertError(() -> service(llm).generateSuggestion(agent, ticketId), ErrorCode.RESOURCE_NOT_FOUND);
        verifyNoInteractions(knowledge, llm);
    }

    @Test
    void customersAndClosedTicketsCannotUseCopilot() {
        var customer = new ActorPrincipal(UUID.randomUUID(), "c@clarune.local", UserRole.CUSTOMER, true);
        assertError(() -> service(new MockLLMProviderAdapter()).generateSuggestion(customer, ticketId), ErrorCode.FORBIDDEN);

        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(context(TicketStatus.CLOSED, 3, "Tivi hỏng"));
        assertError(() -> service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId),
                ErrorCode.INVALID_TICKET_TRANSITION);
        verifyNoInteractions(knowledge);
    }

    @Test
    void resolvedTicketCannotStartCopilotGeneration() {
        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(context(TicketStatus.RESOLVED, 3, "Tivi hỏng"));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);

        assertError(() -> service(llm).generateSuggestion(agent, ticketId), ErrorCode.INVALID_TICKET_TRANSITION);

        verifyNoInteractions(knowledge, llm);
        verify(repository, never()).save(any());
    }

    /** MVP_CONTRACTS Section 7: discard locks the ticket before the suggestion, like apply. */
    @Test
    void discardLocksTicketBeforeSuggestion() {
        AISuggestion suggestion = AISuggestion.generated(ticketId, agent.userId(), "Bảo hành 24 tháng [1].", "m",
                "v1", 5, Instant.now(), List.of(warranty));
        UUID suggestionId = UUID.randomUUID();
        when(repository.findTicketIdById(suggestionId)).thenReturn(Optional.of(ticketId));
        when(repository.findByIdAndTicketIdForUpdate(suggestionId, ticketId)).thenReturn(Optional.of(suggestion));

        assertThat(service(new MockLLMProviderAdapter()).discard(suggestionId, agent).status())
                .isEqualTo(AISuggestionStatus.DISCARDED);

        InOrder order = inOrder(tickets, repository);
        order.verify(tickets).lockTicket(ticketId, agent);
        order.verify(repository).findByIdAndTicketIdForUpdate(suggestionId, ticketId);
    }

    /** FR-AI-01: an enabled ADMIN may generate; a disabled account may not. */
    @Test
    void frAi01AdminCanGenerateAndDisabledAccountCannot() {
        var admin = new ActorPrincipal(UUID.randomUUID(), "admin@clarune.local", UserRole.ADMIN, true);
        when(principals.loadActiveActor(admin.userId())).thenReturn(admin);
        when(tickets.getForSuggestion(ticketId, admin)).thenReturn(context(TicketStatus.IN_PROGRESS, 3, "Tivi hỏng"));
        when(knowledge.search(anyString(), eq(admin), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        assertThat(service(new MockLLMProviderAdapter()).generateSuggestion(admin, ticketId).status())
                .isEqualTo(AISuggestionStatus.GENERATED);

        var disabled = new ActorPrincipal(agent.userId(), agent.email(), UserRole.AGENT, false);
        assertError(() -> service(new MockLLMProviderAdapter()).generateSuggestion(disabled, ticketId),
                ErrorCode.ACCOUNT_DISABLED);
    }

    /** FR-AI-03: at most app.ai.top-k chunks reach the model even if the retriever returns more. */
    @Test
    void frAi03OnlyTopKChunksReachTheModel() {
        var many = IntStream.range(0, 7).mapToObj(i -> chunk("Chính sách " + i, "Nội dung chính sách số " + i + ".", 0.9))
                .toList();
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(many);
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
        when(llm.generateDraft(any(), any())).thenReturn(
                new LLMChatProviderPort.Draft("Theo chính sách [1].", List.of(many.getFirst().chunkId().toString()), "m"));

        service(llm).generateSuggestion(agent, ticketId);

        var input = ArgumentCaptor.forClass(LLMChatProviderPort.Input.class);
        verify(llm).generateDraft(input.capture(), any());
        assertThat(input.getValue().sources()).hasSize(5);
    }

    /** FR-AI-04: an over-long answer or one containing a NUL character is not saved as a draft. */
    @Test
    void frAi04OverlongOrBinaryAnswersAreRejected() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        String id = warranty.chunkId().toString();
        for (String answer : List.of("a".repeat(3000) + " [1]", "Bảo hành\0 [1]")) {
            LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
            when(llm.generateDraft(any(), any())).thenReturn(new LLMChatProviderPort.Draft(answer, List.of(id), "m"));
            assertError(() -> service(llm).generateSuggestion(agent, ticketId), ErrorCode.AI_PROVIDER_ERROR);
        }
        var saved = ArgumentCaptor.forClass(AISuggestion.class);
        verify(repository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues()).allSatisfy(suggestion -> {
            assertThat(suggestion.getStatus()).isEqualTo(AISuggestionStatus.FAILED);
            assertThat(suggestion.getErrorCode()).isEqualTo(AISuggestionApplicationService.INVALID_OUTPUT);
        });
    }

    /** FR-AI-06: when the model itself abstains the attempt is INSUFFICIENT_EVIDENCE, not a draft. */
    @Test
    void frAi06ModelAbstainingIsInsufficientEvidence() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
        when(llm.generateDraft(any(), any())).thenReturn(new LLMChatProviderPort.Draft(null, List.of(), "m"));

        AISuggestionDto dto = service(llm).generateSuggestion(agent, ticketId);

        assertThat(dto.status()).isEqualTo(AISuggestionStatus.INSUFFICIENT_EVIDENCE);
        assertThat(dto.suggestedText()).isNull();
        assertThat(dto.citations()).isEmpty();
    }

    /** MVP_CONTRACTS Section 7: access is rechecked before saving; a revoked agent gets nothing stored. */
    @Test
    void accessRevokedWhileDraftingSavesNothing() {
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        when(tickets.getForSuggestion(ticketId, agent))
                .thenReturn(context(TicketStatus.IN_PROGRESS, 3, "Tivi hỏng"))
                .thenThrow(AppException.notFound("Không tìm thấy phiếu."));

        assertError(() -> service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId),
                ErrorCode.RESOURCE_NOT_FOUND);
        verify(repository, never()).save(any());
    }

    /** MVP_CONTRACTS Section 9: history rechecks ticket access on every read (e.g. after reassign). */
    @Test
    void historyRechecksAccessOnEveryRead() {
        when(tickets.getForSuggestion(ticketId, agent)).thenThrow(AppException.notFound("Không tìm thấy phiếu."));

        assertError(() -> service(new MockLLMProviderAdapter()).listHistory(agent, ticketId), ErrorCode.RESOURCE_NOT_FOUND);
        verify(repository, never()).findTop50ByTicketIdOrderByCreatedAtDescIdDesc(any());
    }

    /** FR-AI-09: provider calls beyond app.ai.concurrency are refused instead of queued. */
    @Test
    void frAi09ConcurrentCallsBeyondTheLimitAreRefused() throws Exception {
        var otherAgent = new ActorPrincipal(UUID.randomUUID(), "other@clarune.local", UserRole.AGENT, true);
        when(principals.loadActiveActor(otherAgent.userId())).thenReturn(otherAgent);
        when(tickets.getForSuggestion(ticketId, otherAgent)).thenReturn(context(TicketStatus.IN_PROGRESS, 3, "Tivi hỏng"));
        when(knowledge.search(anyString(), eq(otherAgent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        var inProvider = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        LLMChatProviderPort slow = mock(LLMChatProviderPort.class);
        when(slow.generateDraft(any(), any())).thenAnswer(call -> {
            inProvider.countDown();
            release.await(5, TimeUnit.SECONDS);
            return new LLMChatProviderPort.Draft("Bảo hành [1].", List.of(warranty.chunkId().toString()), "m");
        });
        var service = new AISuggestionApplicationService(tickets, knowledge, slow, repository, feedback,
                principals, mock(PlatformTransactionManager.class), 5, MIN_SIMILARITY, Duration.ofSeconds(10), 1, 100);
        try (var pool = Executors.newSingleThreadExecutor()) {
            var first = pool.submit(() -> service.generateSuggestion(agent, ticketId));
            assertThat(inProvider.await(5, TimeUnit.SECONDS)).isTrue();
            assertError(() -> service.generateSuggestion(otherAgent, ticketId), ErrorCode.AI_RATE_LIMITED);
            release.countDown();
            assertThat(first.get(5, TimeUnit.SECONDS).status()).isEqualTo(AISuggestionStatus.GENERATED);
            assertThat(service.generateSuggestion(otherAgent, ticketId).status()).isEqualTo(AISuggestionStatus.GENERATED);
        }
    }

    @Test
    void frAi09AllowsOnlyOneInFlightGenerationPerAgent() throws Exception {
        var otherAgent = new ActorPrincipal(UUID.randomUUID(), "other@clarune.local", UserRole.AGENT, true);
        when(principals.loadActiveActor(otherAgent.userId())).thenReturn(otherAgent);
        when(tickets.getForSuggestion(ticketId, otherAgent)).thenReturn(context(TicketStatus.IN_PROGRESS, 3, "Tivi hỏng"));
        when(knowledge.search(anyString(), any(ActorPrincipal.class), anyInt(), anyDouble())).thenReturn(List.of(warranty));
        var inProvider = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var draft = new LLMChatProviderPort.Draft("Bảo hành [1].", List.of(warranty.chunkId().toString()), "m");
        LLMChatProviderPort llm = mock(LLMChatProviderPort.class);
        when(llm.generateDraft(any(), any())).thenAnswer(call -> {
            inProvider.countDown();
            assertThat(release.await(5, TimeUnit.SECONDS)).isTrue();
            return draft;
        }).thenReturn(draft);
        var service = service(llm, Duration.ofSeconds(10), 100);

        try (var pool = Executors.newSingleThreadExecutor()) {
            var first = pool.submit(() -> service.generateSuggestion(agent, ticketId));
            try {
                assertThat(inProvider.await(5, TimeUnit.SECONDS)).isTrue();
                assertError(() -> service.generateSuggestion(agent, ticketId), ErrorCode.AI_RATE_LIMITED);
                assertThat(service.generateSuggestion(otherAgent, ticketId).status()).isEqualTo(AISuggestionStatus.GENERATED);
            } finally {
                release.countDown();
            }
            assertThat(first.get(5, TimeUnit.SECONDS).status()).isEqualTo(AISuggestionStatus.GENERATED);
            assertThat(service.generateSuggestion(agent, ticketId).status()).isEqualTo(AISuggestionStatus.GENERATED);
        }
    }

    /** Follow-up messages may hide the issue; retrieval falls back to subject + first message. */
    @Test
    void fallsBackToTheOriginalIssueWhenTheThreadFindsNothing() {
        var issue = new TicketContext.PublicMessageItem(UUID.randomUUID(), UUID.randomUUID(), UserRole.CUSTOMER,
                "Tivi không lên nguồn sau khi cúp điện", Instant.parse("2026-12-01T08:00:00Z"));
        var followUp = new TicketContext.PublicMessageItem(UUID.randomUUID(), UUID.randomUUID(), UserRole.CUSTOMER,
                "Cảm ơn shop, mình chờ nhé", Instant.parse("2026-12-01T08:05:00Z"));
        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(new TicketContext(ticketId, "TK-0001",
                "Tivi Sony không lên nguồn", TicketStatus.IN_PROGRESS, UUID.randomUUID(), agent.userId(), 3,
                List.of(issue, followUp)));
        when(knowledge.search(anyString(), eq(agent), anyInt(), anyDouble())).thenReturn(List.of(), List.of(warranty));

        assertThat(service(new MockLLMProviderAdapter()).generateSuggestion(agent, ticketId).status())
                .isEqualTo(AISuggestionStatus.GENERATED);
        var queries = ArgumentCaptor.forClass(String.class);
        verify(knowledge, times(2)).search(queries.capture(), eq(agent), anyInt(), anyDouble());
        assertThat(queries.getAllValues().get(1)).contains("cúp điện").doesNotContain("Cảm ơn");
    }

    /** MVP_CONTRACTS Section 8: 429 quota, 504 AI timeout, 502 provider/output, 409 state. */
    @Test
    void failuresUseTheContractHttpStatuses() {
        assertThat(AISuggestionApplicationService.failure("AI_RATE_LIMITED").getHttpStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(AISuggestionApplicationService.failure("AI_PROVIDER_TIMEOUT").getHttpStatus()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
        assertThat(AISuggestionApplicationService.failure(AISuggestionApplicationService.INVALID_CITATION).getHttpStatus())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(AISuggestionApplicationService.failure(AISuggestionApplicationService.SOURCE_UNAVAILABLE).getHttpStatus())
                .isEqualTo(HttpStatus.CONFLICT);
        assertThat(AISuggestionApplicationService.failure("TICKET_VERSION_CONFLICT").getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    private AISuggestionApplicationService service(LLMChatProviderPort llm) {
        return service(llm, Duration.ofSeconds(5), 100);
    }

    private AISuggestionApplicationService service(LLMChatProviderPort llm, Duration timeout, int requestsPerMinute) {
        return new AISuggestionApplicationService(tickets, knowledge, llm, repository, feedback,
                principals, mock(PlatformTransactionManager.class), 5, MIN_SIMILARITY, timeout, 4, requestsPerMinute);
    }

    private AISuggestion savedSuggestion() {
        var saved = ArgumentCaptor.forClass(AISuggestion.class);
        verify(repository).save(saved.capture());
        return saved.getValue();
    }

    private static void assertError(Runnable action, ErrorCode code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(AppException.class,
                error -> assertThat(error.getErrorCode()).isEqualTo(code));
    }

    private TicketContext context(TicketStatus status, long version, String body) {
        var message = new TicketContext.PublicMessageItem(UUID.randomUUID(), UUID.randomUUID(), UserRole.CUSTOMER,
                body, Instant.parse("2026-12-01T08:00:00Z"));
        return new TicketContext(ticketId, "TK-0001", "Tivi Sony không lên nguồn", status, UUID.randomUUID(),
                agent.userId(), version, List.of(message));
    }

    private static RetrievedChunk chunk(String title, String content, double score) {
        return new RetrievedChunk(UUID.randomUUID(), UUID.randomUUID(), title, 0, 2, content, score);
    }
}
