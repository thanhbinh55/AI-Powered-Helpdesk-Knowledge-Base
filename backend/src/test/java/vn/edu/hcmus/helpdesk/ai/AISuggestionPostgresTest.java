package vn.edu.hcmus.helpdesk.ai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmus.helpdesk.ai.application.AISuggestionApplicationService;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionStatus;
import vn.edu.hcmus.helpdesk.ai.infrastructure.AISuggestionRepository;
import vn.edu.hcmus.helpdesk.ai.infrastructure.MockLLMProviderAdapter;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionDto;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.knowledge.port.KnowledgeRetriever;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketStatus;
import vn.edu.hcmus.helpdesk.ticket.port.TicketContext;
import vn.edu.hcmus.helpdesk.ticket.port.TicketContextProvider;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Runs against the Flyway V1-V5 schema (Hibernate validates the entity mapping on startup).
 * BR-12 citation snapshot survives archive; MVP_CONTRACTS double-send and send/discard: only one action wins.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
@Import({AISuggestionApplicationService.class, MockLLMProviderAdapter.class})
class AISuggestionPostgresTest {
    private static final String EXCERPT = "Tivi được bảo hành 24 tháng tại nhà kể từ ngày mua.";

    @Autowired
    private AISuggestionRepository repository;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PlatformTransactionManager transactions;
    @Autowired
    private AISuggestionApplicationService service;
    @MockBean
    private TicketContextProvider tickets;
    @MockBean
    private KnowledgeRetriever knowledge;

    private final UUID ticketId = UUID.randomUUID();
    private final UUID documentId = UUID.randomUUID();
    private final UUID chunkId = UUID.randomUUID();
    private ActorPrincipal agent;

    @BeforeEach
    void seed() {
        UUID agentId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        agent = new ActorPrincipal(agentId, agentId + "@clarune.local", UserRole.AGENT, true);
        insertUser(agentId, "AGENT");
        insertUser(customerId, "CUSTOMER");
        jdbc.update("""
                INSERT INTO tickets (id, ticket_number, requester_id, assigned_agent_id, subject, status)
                VALUES (?, ?, ?, ?, 'Tivi không lên nguồn', 'IN_PROGRESS')
                """, ticketId, "TK-" + ticketId.toString().substring(0, 8), customerId, agentId);
        jdbc.update("""
                INSERT INTO knowledge_documents
                    (id, title, original_filename, storage_key, mime_type, size_bytes, content_hash, status, published, uploaded_by)
                VALUES (?, 'Chính sách bảo hành tivi', 'bao-hanh.md', ?, 'text/markdown', 100, 'hash', 'READY', TRUE, ?)
                """, documentId, "kb/" + documentId, agentId);
        jdbc.update("""
                INSERT INTO knowledge_chunks (id, document_id, chunk_index, page_number, content, embedding)
                VALUES (?, ?, 0, 3, ?, array_fill(0.1::real, ARRAY[768])::vector)
                """, chunkId, documentId, EXCERPT);

        when(tickets.getForSuggestion(ticketId, agent)).thenReturn(new TicketContext(ticketId, "TK-1",
                "Tivi không lên nguồn", TicketStatus.IN_PROGRESS, customerId, agentId, 0, List.of(
                new TicketContext.PublicMessageItem(UUID.randomUUID(), customerId, UserRole.CUSTOMER,
                        "Tivi mua 3 tháng không lên nguồn, có được bảo hành không?", Instant.now()))));
        when(knowledge.search(anyString(), any(), anyInt(), anyDouble())).thenReturn(List.of(new RetrievedChunk(
                chunkId, documentId, "Chính sách bảo hành tivi", 0, 3, EXCERPT, 0.93)));
        when(knowledge.areChunksStillPublishable(any())).thenReturn(true);
    }

    @Test
    void br12HistoryKeepsCitationSnapshotAfterDocumentIsArchived() {
        AISuggestionDto generated = service.generateSuggestion(agent, ticketId);
        assertThat(generated.id()).isNotNull();

        jdbc.update("UPDATE knowledge_documents SET status = 'ARCHIVED', published = FALSE, title = 'Bản cũ' WHERE id = ?",
                documentId);
        jdbc.update("UPDATE knowledge_chunks SET content = 'Nội dung đã sửa' WHERE id = ?", chunkId);

        List<AISuggestionDto> history = service.listHistory(agent, ticketId);
        assertThat(history).singleElement().satisfies(item -> {
            assertThat(item.status()).isEqualTo(AISuggestionStatus.GENERATED);
            assertThat(item.citations()).singleElement().satisfies(citation -> {
                assertThat(citation.chunkId()).isEqualTo(chunkId);
                assertThat(citation.documentTitle()).isEqualTo("Chính sách bảo hành tivi");
                assertThat(citation.excerpt()).isEqualTo(EXCERPT);
                assertThat(citation.pageNumber()).isEqualTo(3);
                assertThat(citation.citationOrder()).isEqualTo(1);
            });
        });
    }

    @Test
    void doubleSendOfTheSameSuggestionLetsOnlyOneWin() throws Exception {
        UUID suggestionId = service.generateSuggestion(agent, ticketId).id();
        var tx = new TransactionTemplate(transactions);
        var firstHoldsLock = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Future<?> first = pool.submit(() -> tx.executeWithoutResult(status -> {
                service.lockGenerated(suggestionId, ticketId);
                firstHoldsLock.countDown();
                pause();
                service.markApplied(suggestionId, Instant.now());
            }));
            assertThat(firstHoldsLock.await(5, TimeUnit.SECONDS)).isTrue();
            Future<?> second = pool.submit(() -> tx.executeWithoutResult(status -> {
                service.lockGenerated(suggestionId, ticketId);
                service.markApplied(suggestionId, Instant.now());
            }));
            first.get(10, TimeUnit.SECONDS);
            assertThatThrownBy(() -> second.get(10, TimeUnit.SECONDS)).cause()
                    .isInstanceOfSatisfying(AppException.class, error ->
                            assertThat(error.getErrorCode()).isEqualTo(ErrorCode.SUGGESTION_NOT_APPLICABLE));
        }
        assertThat(repository.findById(suggestionId)).get().satisfies(suggestion -> {
            assertThat(suggestion.getStatus()).isEqualTo(AISuggestionStatus.APPLIED);
            assertThat(suggestion.getAppliedAt()).isNotNull();
        });
    }

    @Test
    void discardOnlyWorksOnceAndBlocksLaterApply() {
        UUID suggestionId = service.generateSuggestion(agent, ticketId).id();

        assertThat(service.discard(suggestionId, agent).status()).isEqualTo(AISuggestionStatus.DISCARDED);
        assertThatThrownBy(() -> service.discard(suggestionId, agent)).isInstanceOfSatisfying(AppException.class,
                error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.SUGGESTION_NOT_APPLICABLE));
        assertThatThrownBy(() -> new TransactionTemplate(transactions).executeWithoutResult(
                status -> service.lockGenerated(suggestionId, ticketId)))
                .isInstanceOfSatisfying(AppException.class,
                        error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.SUGGESTION_NOT_APPLICABLE));
    }

    /** A row held by another transaction makes discard fail fast instead of tying up a pooled connection. */
    @Test
    void discardWaitingOnALockedSuggestionTimesOut() throws Exception {
        UUID suggestionId = service.generateSuggestion(agent, ticketId).id();
        var holding = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var pool = Executors.newSingleThreadExecutor()) {
            Future<?> holder = pool.submit(() -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
                jdbc.queryForObject("SELECT id FROM ai_suggestions WHERE id = ? FOR UPDATE", UUID.class, suggestionId);
                holding.countDown();
                try {
                    release.await(30, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }));
            assertThat(holding.await(5, TimeUnit.SECONDS)).isTrue();
            try {
                assertTimeoutPreemptively(Duration.ofSeconds(6),
                        () -> assertThatThrownBy(() -> service.discard(suggestionId, agent)).isNotNull());
            } finally {
                release.countDown();
                holder.get(10, TimeUnit.SECONDS);
            }
        }
        assertThat(repository.findById(suggestionId)).get()
                .extracting(suggestion -> suggestion.getStatus()).isEqualTo(AISuggestionStatus.GENERATED);
    }

    private void insertUser(UUID id, String role) {
        jdbc.update("INSERT INTO users (id, email, password_hash, full_name, role) VALUES (?, ?, 'x', 'Người dùng thử', ?)",
                id, id + "@clarune.local", role);
    }

    private static void pause() {
        try {
            Thread.sleep(300);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
