package vn.edu.hcmus.helpdesk.knowledge;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hcmus.helpdesk.ai.application.AISuggestionApplicationService;
import vn.edu.hcmus.helpdesk.ai.infrastructure.LLMChatProviderPort;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.identity.infrastructure.*;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionWorker;
import vn.edu.hcmus.helpdesk.knowledge.port.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifies publication filters, role checks and source locking with the real AI-save transaction. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgePublicationPostgresTest {
    private static final Path STORAGE = createStorage();
    @Autowired KnowledgeApplicationService service;
    @Autowired KnowledgeRetriever retriever;
    @Autowired KnowledgeIngestionWorker worker;
    @Autowired AISuggestionApplicationService ai;
    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;
    @Autowired JwtTokenProvider tokens;
    @Autowired UserRepository users;
    @Autowired PlatformTransactionManager manager;
    @MockBean EmbeddingProvider embedding;
    @MockBean LLMChatProviderPort llm;
    private ActorPrincipal admin, agent, customer;
    private String adminToken, agentToken, customerToken;
    private UUID ticket;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.storage.knowledge-dir", STORAGE::toString);
    }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-publication-test-"); }
        catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void setup() {
        admin = account(UserRole.ADMIN);
        agent = account(UserRole.AGENT);
        customer = account(UserRole.CUSTOMER);
        adminToken = token(admin);
        agentToken = token(agent);
        customerToken = token(customer);
        ticket = UUID.randomUUID();
        db.update("insert into tickets(id,ticket_number,requester_id,assigned_agent_id,subject,status) values(?,?,?,?,'TV warranty','IN_PROGRESS')",
                ticket, "KB-" + ticket.toString().substring(0, 16), customer.userId(), agent.userId());
        when(embedding.embed(anyString())).thenAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new EmbeddingResult("test-768", 768, vector(1, 0));
        });
        when(llm.generateDraft(any(), any())).thenAnswer(call -> {
            LLMChatProviderPort.Input input = call.getArgument(0);
            return new LLMChatProviderPort.Draft("Kiểm tra nguồn điện theo hướng dẫn [1].",
                    List.of(input.sources().getFirst().chunkId().toString()), "test-llm");
        });
    }

    private ActorPrincipal account(UserRole role) {
        UUID id = UUID.randomUUID();
        String email = id + "@example.test";
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture',?,?)", id, email, role.name(), role.name());
        return new ActorPrincipal(id, email, role, true);
    }

    private String token(ActorPrincipal actor) {
        return "Bearer " + tokens.generateAccessToken(users.findById(actor.userId()).orElseThrow(), Instant.now());
    }

    private UUID upload() {
        return service.uploadDocument(admin, "TV policy", new MockMultipartFile("file", "policy.md", "text/markdown",
                "# Warranty\nCheck TV power".getBytes())).id();
    }

    private UUID ready() {
        UUID id = upload();
        worker.pollAndProcessNextJob();
        assertThat(db.queryForObject("select status from knowledge_documents where id=?", String.class, id)).isEqualTo("READY");
        return id;
    }

    private UUID chunk(UUID documentId) {
        return db.queryForObject("select id from knowledge_chunks where document_id=? order by chunk_index limit 1", UUID.class, documentId);
    }

    private static float[] vector(float first, float second) {
        float[] result = new float[768];
        result[0] = first;
        result[1] = second;
        return result;
    }

    @AfterEach
    void cleanup() throws Exception {
        db.update("delete from ai_suggestion_sources where suggestion_id in(select id from ai_suggestions where ticket_id=?)", ticket);
        db.update("delete from ai_suggestions where ticket_id=?", ticket);
        db.update("delete from ticket_messages where ticket_id=?", ticket);
        db.update("delete from ticket_events where ticket_id=?", ticket);
        db.update("delete from tickets where id=?", ticket);
        db.update("delete from knowledge_chunks where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_ingestion_jobs where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_documents where uploaded_by=?", admin.userId());
        for (var actor : List.of(admin, agent, customer)) db.update("delete from users where id=?", actor.userId());
        try (var files = Files.list(STORAGE)) { for (Path path : files.toList()) Files.delete(path); }
    }

    @Test
    void httpPublicationDetailAndArchivePreserveSectionsAndMetadata() throws Exception {
        UUID id = ready();
        mvc.perform(post("/api/v1/knowledge/documents/{id}/publish", id).header("Authorization", agentToken))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/knowledge/documents/{id}/publish", id).header("Authorization", adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.published").value(true));
        var publishedAt = service.publish(admin, id).publishedAt();
        assertThat(service.publish(admin, id).publishedAt()).isEqualTo(publishedAt);
        db.update("insert into knowledge_chunks(id,document_id,chunk_index,page_number,content,embedding) values(?,?,1,2,'Second section',cast(? as vector))",
                UUID.randomUUID(), id, Arrays.toString(vector(1, 0)));
        mvc.perform(get("/api/v1/knowledge/documents/{id}", id).param("chunkPage", "1").param("chunkSize", "1")
                        .header("Authorization", agentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.chunkCount").value(2)).andExpect(jsonPath("$.data.chunkPage.totalPages").value(2))
                .andExpect(jsonPath("$.data.chunks[0].pageNumber").value(2))
                .andExpect(jsonPath("$.data.storageKey").doesNotExist())
                .andExpect(jsonPath("$.data.chunks[0].embedding").doesNotExist());
        mvc.perform(post("/api/v1/knowledge/documents/{id}/archive", id).header("Authorization", adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.data.published").value(false)).andExpect(jsonPath("$.data.archivedAt").isNotEmpty());
        mvc.perform(get("/api/v1/knowledge/documents/{id}", id).header("Authorization", agentToken)).andExpect(status().isNotFound());
        assertThat(db.queryForObject("select count(*) from knowledge_chunks where document_id=?", Integer.class, id)).isEqualTo(2);
    }

    @Test
    void searchFiltersBeforeTopKAndEmbedsEachQueryOnlyOnce() throws Exception {
        UUID allowed = ready();
        service.publish(admin, allowed);
        db.update("update knowledge_chunks set embedding=cast(? as vector) where document_id=?", Arrays.toString(vector(0.8f, 0.6f)), allowed);
        UUID unpublished = ready();
        UUID archived = ready();
        service.archive(admin, archived);
        clearInvocations(embedding);
        var results = retriever.search("TV", agent, 1, 0.72);
        assertThat(results).singleElement().satisfies(result -> {
            assertThat(result.documentId()).isEqualTo(allowed);
            assertThat(result.similarityScore()).isBetween(0.79, 0.81);
        });
        verify(embedding, times(1)).embed("TV");
        assertThat(retriever.search("TV", agent, 1, 0.9)).isEmpty();
        mvc.perform(get("/api/v1/knowledge/search").param("q", "TV").param("limit", "1").header("Authorization", agentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].documentId").value(allowed.toString()))
                .andExpect(jsonPath("$.data[0].chunkIndex").value(0))
                .andExpect(jsonPath("$.data[0].excerpt").isNotEmpty());
        mvc.perform(get("/api/v1/knowledge/search").param("q", "TV").header("Authorization", customerToken))
                .andExpect(status().isForbidden());
        service.archive(admin, allowed);
        assertThat(retriever.search("TV", agent, 1, 0.72)).isEmpty();
        assertThat(unpublished).isNotEqualTo(allowed);
    }

    @Test
    void invalidQueriesAndVectorsFailBeforeReturningResults() throws Exception {
        clearInvocations(embedding);
        for (String limit : List.of("0", "21")) {
            mvc.perform(get("/api/v1/knowledge/search").param("q", "TV").param("limit", limit).header("Authorization", agentToken))
                    .andExpect(status().isBadRequest());
        }
        assertThatThrownBy(() -> retriever.search(" ", agent, 1, 0.72)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> retriever.search("TV", agent, 1, Double.NaN)).isInstanceOf(AppException.class);
        verifyNoInteractions(embedding);
        when(embedding.embed(anyString())).thenReturn(new EmbeddingResult("bad", 768, new float[768]));
        mvc.perform(get("/api/v1/knowledge/search").param("q", "TV").header("Authorization", agentToken))
                .andExpect(status().isBadGateway()).andExpect(jsonPath("$.error.code").value("AI_PROVIDER_ERROR"));
    }

    @Test
    void retriesSameJobOnlyOnceAndPreservesItsBudget() throws Exception {
        UUID id = upload();
        UUID job = db.queryForObject("select id from knowledge_ingestion_jobs where document_id=?", UUID.class, id);
        mvc.perform(post("/api/v1/knowledge/documents/{id}/publish", id).header("Authorization", adminToken)).andExpect(status().isConflict());
        db.update("update knowledge_documents set status='FAILED',failure_code='AI_PROVIDER_ERROR' where id=?", id);
        db.update("update knowledge_ingestion_jobs set status='FAILED',attempts=1,last_error_code='AI_PROVIDER_ERROR' where id=?", job);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Integer> retry = () -> {
                ready.countDown();
                assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                var response = mvc.perform(post("/api/v1/knowledge/documents/{id}/retry", id).header("Authorization", adminToken))
                        .andReturn().getResponse();
                if (response.getStatus() == 409) assertThat(response.getContentAsString()).contains("DOCUMENT_NOT_READY");
                return response.getStatus();
            };
            var first = executor.submit(retry);
            var second = executor.submit(retry);
            try { assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue(); }
            finally { start.countDown(); }
            assertThat(List.of(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS))).containsExactlyInAnyOrder(200, 409);
        }
        assertThat(db.queryForObject("select attempts from knowledge_ingestion_jobs where id=?", Integer.class, job)).isEqualTo(1);
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs where document_id=?", Integer.class, id)).isEqualTo(1);
        assertThat(db.queryForObject("select status from knowledge_ingestion_jobs where id=?", String.class, job)).isEqualTo("PENDING");
        assertThat(db.queryForObject("select last_error_code from knowledge_ingestion_jobs where id=?", String.class, job)).isNull();
        assertThat(db.queryForObject("select status from knowledge_documents where id=?", String.class, id)).isEqualTo("PROCESSING");
        assertThat(db.queryForObject("select failure_code from knowledge_documents where id=?", String.class, id)).isNull();
        assertThat(db.queryForObject("select count(*) from knowledge_chunks where document_id=?", Integer.class, id)).isZero();
        db.update("update knowledge_documents set status='FAILED' where id=?", id);
        db.update("update knowledge_ingestion_jobs set status='FAILED',attempts=3 where id=?", job);
        mvc.perform(post("/api/v1/knowledge/documents/{id}/retry", id).header("Authorization", adminToken))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("INGESTION_ATTEMPTS_EXHAUSTED"));
        assertThat(db.queryForObject("select attempts from knowledge_ingestion_jobs where id=?", Integer.class, job)).isEqualTo(3);
        assertThat(db.queryForObject("select status from knowledge_ingestion_jobs where id=?", String.class, job)).isEqualTo("FAILED");
    }

    @Test
    void archiveCancelsQueuedAndRunningJobsWithoutRevivingTheDocument() {
        for (String state : List.of("PENDING", "RUNNING")) {
            UUID id = upload();
            if (state.equals("RUNNING")) {
                db.update("update knowledge_documents set status='PROCESSING' where id=?", id);
                db.update("update knowledge_ingestion_jobs set status='RUNNING',attempts=1,lease_token=?,locked_until=now()+interval '1 minute' where document_id=?",
                        UUID.randomUUID(), id);
            }
            service.archive(admin, id);
            var archived = service.getDocument(admin, id);
            assertThat(service.archive(admin, id).archivedAt()).isEqualTo(archived.archivedAt());
            var job = db.queryForMap("select status,lease_token,locked_until,last_error_code from knowledge_ingestion_jobs where document_id=?", id);
            assertThat(job.get("status")).isEqualTo("FAILED");
            assertThat(job.get("last_error_code")).isEqualTo("DOCUMENT_ARCHIVED");
            assertThat(job.get("lease_token")).isNull();
            assertThat(job.get("locked_until")).isNull();
            worker.pollAndProcessNextJob();
            assertThat(service.getDocument(admin, id).status().name()).isEqualTo("ARCHIVED");
            assertThatThrownBy(() -> service.retry(admin, id)).isInstanceOf(AppException.class);
        }
    }

    @Test
    void sourceCheckValidatesAllUniqueIdsAndRequiresTheSaveTransaction() {
        UUID id = ready();
        service.publish(admin, id);
        UUID chunk = chunk(id);
        var transaction = new TransactionTemplate(manager);
        assertThat(transaction.<Boolean>execute(status -> retriever.areChunksStillPublishable(List.of(chunk, chunk)))).isTrue();
        assertThat(transaction.<Boolean>execute(status -> retriever.areChunksStillPublishable(List.of(chunk, UUID.randomUUID())))).isFalse();
        assertThat(transaction.<Boolean>execute(status -> retriever.areChunksStillPublishable(List.of()))).isFalse();
        assertThatThrownBy(() -> retriever.areChunksStillPublishable(List.of(chunk)))
                .isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
        service.archive(admin, id);
        assertThat(transaction.<Boolean>execute(status -> retriever.areChunksStillPublishable(List.of(chunk)))).isFalse();
    }

    @Test
    void archiveWaitsForSourceGuardUntilTheSaveTransactionCommits() throws Exception {
        UUID id = ready();
        service.publish(admin, id);
        UUID chunk = chunk(id);
        var guarded = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var save = executor.submit(() -> new TransactionTemplate(manager).executeWithoutResult(status -> {
                assertThat(retriever.areChunksStillPublishable(List.of(chunk))).isTrue();
                guarded.countDown();
                try { assertThat(release.await(5, TimeUnit.SECONDS)).isTrue(); }
                catch (InterruptedException exception) { throw new IllegalStateException(exception); }
            }));
            assertThat(guarded.await(5, TimeUnit.SECONDS)).isTrue();
            var archiveStarted = new CountDownLatch(1);
            var archive = executor.submit(() -> { archiveStarted.countDown(); return service.archive(admin, id); });
            assertThat(archiveStarted.await(5, TimeUnit.SECONDS)).isTrue();
            try {
                assertThatThrownBy(() -> archive.get(150, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            } finally { release.countDown(); }
            save.get(5, TimeUnit.SECONDS);
            assertThat(archive.get(5, TimeUnit.SECONDS).status().name()).isEqualTo("ARCHIVED");
        }
    }

    @Test
    void aiSaveKeepsCitationSnapshotAfterArchive() {
        UUID id = ready();
        service.publish(admin, id);
        var suggestion = ai.generateSuggestion(agent, ticket);
        assertThat(suggestion.status().name()).isEqualTo("GENERATED");
        String excerpt = suggestion.citations().getFirst().excerpt();
        service.archive(admin, id);
        assertThat(ai.listHistory(agent, ticket).getFirst().citations().getFirst().excerpt()).isEqualTo(excerpt);
        assertThat(db.queryForObject("select count(*) from knowledge_chunks where document_id=?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void archiveBeforeAiSavePreventsNewCitation() {
        UUID id = ready();
        service.publish(admin, id);
        doAnswer(call -> {
            LLMChatProviderPort.Input input = call.getArgument(0);
            service.archive(admin, id);
            return new LLMChatProviderPort.Draft("Kiểm tra nguồn điện [1].",
                    List.of(input.sources().getFirst().chunkId().toString()), "test-llm");
        }).when(llm).generateDraft(any(), any());
        assertThatThrownBy(() -> ai.generateSuggestion(agent, ticket)).isInstanceOf(AppException.class);
        assertThat(db.queryForObject("select status from ai_suggestions where ticket_id=?", String.class, ticket)).isEqualTo("FAILED");
        assertThat(db.queryForObject("select count(*) from ai_suggestion_sources s join ai_suggestions a on a.id=s.suggestion_id where a.ticket_id=?", Integer.class, ticket)).isZero();
    }
}
