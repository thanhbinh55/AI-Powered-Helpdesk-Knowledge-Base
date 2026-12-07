package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmus.helpdesk.common.ai.DeterministicMockEmbeddingProvider;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.port.*;
import vn.edu.hcmus.helpdesk.knowledge.port.DocumentParserPort.ParsedPage;
import org.apache.pdfbox.pdmodel.*;
import java.io.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyString;

/** Tests actual SKIP LOCKED acquisition, lease ownership, rollback and retry limits. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeWorkerPostgresTest {
    private static final Path STORAGE = createStorage();
    @Autowired KnowledgeIngestionWorker worker;
    @Autowired KnowledgeApplicationService service;
    @Autowired KnowledgeIngestionJobRepository jobs;
    @Autowired KnowledgeDocumentRepository documents;
    @Autowired KnowledgeChunkRepository chunks;
    @Autowired LocalPrivateFileStorageAdapter storage;
    @Autowired PlatformTransactionManager manager;
    @Autowired JdbcTemplate db;
    @MockBean EmbeddingProvider embedding;
    private ActorPrincipal admin;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.storage.knowledge-dir", STORAGE::toString);
    }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-worker-test-"); }
        catch (IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void setup() {
        UUID id = UUID.randomUUID();
        admin = new ActorPrincipal(id, id + "@example.test", UserRole.ADMIN, true);
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture','Admin','ADMIN')", id, admin.email());
        when(embedding.embed(anyString())).thenAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new DeterministicMockEmbeddingProvider().embed(call.getArgument(0));
        });
    }

    @AfterEach
    void cleanup() throws Exception {
        db.update("delete from knowledge_chunks where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_ingestion_jobs where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_documents where uploaded_by=?", admin.userId());
        db.update("delete from users where id=?", admin.userId());
        try (var files = Files.list(STORAGE)) { for (Path path : files.toList()) Files.delete(path); }
    }

    private UUID upload() {
        return service.uploadDocument(admin, "Policy", new MockMultipartFile("file", "policy.md", "text/markdown",
                "# Warranty\nTV power\n## HDMI\nCheck sound".getBytes())).id();
    }

    private String documentState(UUID id) {
        return db.queryForObject("select status from knowledge_documents where id=?", String.class, id);
    }

    private int chunkCount(UUID id) {
        return db.queryForObject("select count(*) from knowledge_chunks where document_id=?", Integer.class, id);
    }

    /** Represents another process with its own claim/completion transaction template. */
    private KnowledgeIngestionWorker anotherWorker() {
        return new KnowledgeIngestionWorker(jobs, documents, chunks, storage, new PdfBoxDocumentParser(),
                new PlainTextMarkdownParser(), new KnowledgeChunker(), embedding, manager,
                Duration.ofSeconds(120), Duration.ofSeconds(60));
    }

    private Map<String, Object> jobState(UUID documentId) {
        return db.queryForMap("select status,attempts,lease_token,locked_until,last_error_code,updated_at from knowledge_ingestion_jobs where document_id=?", documentId);
    }

    private static KnowledgeIngestionWorker.Claim claimTogether(KnowledgeIngestionWorker instance,
            CountDownLatch ready, CountDownLatch start) throws InterruptedException {
        ready.countDown();
        assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
        return instance.claimNext();
    }

    @Test
    void completesOnceAndEmbedsOutsideTheTransaction() {
        UUID id = upload();
        worker.pollAndProcessNextJob();
        assertThat(documentState(id)).isEqualTo("READY");
        assertThat(chunkCount(id)).isEqualTo(2);
        assertThat(db.queryForObject("select published from knowledge_documents where id=?", Boolean.class, id)).isFalse();
        assertThat(db.queryForObject("select status from knowledge_ingestion_jobs where document_id=?", String.class, id)).isEqualTo("COMPLETED");
        worker.pollAndProcessNextJob();
        assertThat(chunkCount(id)).isEqualTo(2);
        verify(embedding, times(2)).embed(anyString());
    }

    @Test
    void scanFailsPermanentlyWithoutCallingEmbedding() throws Exception {
        UUID id;
        try (var pdf = new PDDocument(); var output = new ByteArrayOutputStream()) {
            pdf.addPage(new PDPage());
            pdf.save(output);
            id = service.uploadDocument(admin, "Scan", new MockMultipartFile("file", "scan.pdf", "application/pdf", output.toByteArray())).id();
        }
        worker.pollAndProcessNextJob();
        assertThat(documentState(id)).isEqualTo("FAILED");
        assertThat(db.queryForObject("select failure_code from knowledge_documents where id=?", String.class, id)).isEqualTo("UNSUPPORTED_SCANNED_PDF");
        assertThat(chunkCount(id)).isZero();
        verifyNoInteractions(embedding);
    }

    @Test
    void transientFailureRetriesThreeTimesAndKeepsNoPartialChunks() {
        UUID id = upload();
        when(embedding.embed(anyString())).thenReturn(new DeterministicMockEmbeddingProvider().embed("ok"))
                .thenThrow(new IllegalStateException("private provider details"));
        for (int attempt = 1; attempt <= 3; attempt++) {
            db.update("update knowledge_ingestion_jobs set next_run_at=now() where document_id=?", id);
            worker.pollAndProcessNextJob();
            assertThat(chunkCount(id)).isZero();
            assertThat(db.queryForObject("select attempts from knowledge_ingestion_jobs where document_id=?", Integer.class, id)).isEqualTo(attempt);
        }
        assertThat(documentState(id)).isEqualTo("FAILED");
        assertThat(db.queryForObject("select last_error_code from knowledge_ingestion_jobs where document_id=?", String.class, id)).isEqualTo("INGESTION_ERROR");
    }

    @Test
    void expiredLeaseRejectsOldCompletionAndRecoversFinalCrash() {
        UUID id = upload();
        var old = worker.claimNext();
        db.update("update knowledge_ingestion_jobs set locked_until=now()-interval '1 second' where document_id=?", id);
        var current = worker.claimNext();
        assertThat(current.token()).isNotEqualTo(old.token());
        var section = new KnowledgeIngestionWorker.EmbeddedPage(new ParsedPage("Policy", null),
                new DeterministicMockEmbeddingProvider().embed("Policy").vector());
        worker.complete(old, List.of(section));
        worker.fail(old, "STALE", true);
        assertThat(chunkCount(id)).isZero();
        assertThat(documentState(id)).isEqualTo("PROCESSING");
        worker.complete(current, List.of(section));
        worker.complete(current, List.of(section));
        assertThat(chunkCount(id)).isEqualTo(1);

        UUID exhausted = upload();
        db.update("update knowledge_ingestion_jobs set status='RUNNING',attempts=3,locked_until=now()-interval '1 second' where document_id=?", exhausted);
        worker.claimNext();
        assertThat(documentState(exhausted)).isEqualTo("FAILED");
        var terminal = jobState(exhausted);
        assertThat(terminal.get("status")).isEqualTo("FAILED");
        assertThat(terminal.get("attempts")).isEqualTo(3);
        assertThat(terminal.get("last_error_code")).isEqualTo("INGESTION_ATTEMPTS_EXHAUSTED");
        assertThat(terminal.get("lease_token")).isNull();
        assertThat(terminal.get("locked_until")).isNull();
        assertThat(chunkCount(exhausted)).isZero();
        assertThat(worker.claimNext()).isNull();
    }

    @Test
    void staleCompletionAndFailureAfterNewWorkerCommitPreserveTheWinningData() {
        UUID id = upload();
        var old = worker.claimNext();
        db.update("update knowledge_ingestion_jobs set locked_until=now()-interval '1 second' where document_id=?", id);
        float[] oldVector = new DeterministicMockEmbeddingProvider().embed("W1 obsolete result").vector();
        float[] winnerVector = new DeterministicMockEmbeddingProvider().embed("W2 winning result").vector();
        var obsolete = new KnowledgeIngestionWorker.EmbeddedPage(new ParsedPage("W1 obsolete result", 1), oldVector);
        var winner = new KnowledgeIngestionWorker.EmbeddedPage(new ParsedPage("W2 winning result", 2), winnerVector);
        try (var replacement = anotherWorker()) {
            var current = replacement.claimNext();
            assertThat(current).isNotNull();
            assertThat(current.jobId()).isEqualTo(old.jobId());
            assertThat(current.token()).isNotEqualTo(old.token());
            assertThat(jobState(id).get("attempts")).isEqualTo(2);
            replacement.complete(current, List.of(winner));
            UUID winnerId = db.queryForObject("select id from knowledge_chunks where document_id=?", UUID.class, id);
            var completedJob = jobState(id);
            var readyDocument = db.queryForMap("select status,published,failure_code,updated_at from knowledge_documents where id=?", id);
            assertThat(completedJob.get("status")).isEqualTo("COMPLETED");
            assertThat(completedJob.get("lease_token")).isNull();
            assertThat(completedJob.get("locked_until")).isNull();
            assertThat(readyDocument.get("status")).isEqualTo("READY");
            assertThat(readyDocument.get("published")).isEqualTo(false);
            worker.complete(old, List.of(obsolete));
            worker.fail(old, "STALE_WORKER_FAILURE", true);
            replacement.complete(current, List.of(winner));
            assertThat(jobState(id)).isEqualTo(completedJob);
            assertThat(db.queryForMap("select status,published,failure_code,updated_at from knowledge_documents where id=?", id)).isEqualTo(readyDocument);
            assertThat(chunkCount(id)).isEqualTo(1);
            var saved = chunks.findById(winnerId).orElseThrow();
            assertThat(saved.getContent()).isEqualTo("W2 winning result");
            assertThat(saved.getPageNumber()).isEqualTo(2);
            assertThat(saved.getEmbedding()).containsExactly(winnerVector);
            assertThat(saved.getEmbedding()).isNotEqualTo(oldVector);
        }
    }

    @Test
    void expiredLeaseCannotCompleteOrFailBeforeAnotherWorkerReclaimsIt() {
        UUID id = upload();
        var expired = worker.claimNext();
        db.update("update knowledge_ingestion_jobs set locked_until=now()-interval '1 second' where document_id=?", id);
        var before = jobState(id);
        assertThat(before.get("status")).isEqualTo("RUNNING");
        assertThat(before.get("lease_token")).isEqualTo(expired.token());
        var section = new KnowledgeIngestionWorker.EmbeddedPage(new ParsedPage("Late result", null),
                new DeterministicMockEmbeddingProvider().embed("Late result").vector());
        worker.complete(expired, List.of(section));
        worker.fail(expired, "EXPIRED_WORKER_FAILURE", true);
        assertThat(jobState(id)).isEqualTo(before);
        assertThat(documentState(id)).isEqualTo("PROCESSING");
        assertThat(chunkCount(id)).isZero();
        verifyNoInteractions(embedding);
    }

    @Test
    void concurrentWorkersClaimOneJobOnlyOnce() throws Exception {
        UUID id = upload();
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var replacement = anotherWorker(); var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> claimTogether(worker, ready, start));
            var second = executor.submit(() -> claimTogether(replacement, ready, start));
            try { assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue(); }
            finally { start.countDown(); }
            var claims = java.util.stream.Stream.of(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS))
                    .filter(Objects::nonNull).toList();
            assertThat(claims).singleElement().satisfies(claim -> {
                assertThat(claim.documentId()).isEqualTo(id);
                assertThat(jobState(id).get("lease_token")).isEqualTo(claim.token());
            });
        }
        var running = jobState(id);
        assertThat(running.get("status")).isEqualTo("RUNNING");
        assertThat(running.get("attempts")).isEqualTo(1);
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs where document_id=?", Integer.class, id)).isEqualTo(1);
        assertThat(documentState(id)).isEqualTo("PROCESSING");
        assertThat(chunkCount(id)).isZero();
        verifyNoInteractions(embedding);
    }

    @Test
    void skipLockedDoesNotBlockOrAcquireTheSameJob() throws Exception {
        UUID first = upload();
        UUID second = upload();
        try (var executor = Executors.newSingleThreadExecutor()) {
            var locked = new CountDownLatch(1);
            var release = new CountDownLatch(1);
            var holder = executor.submit(() -> new TransactionTemplate(manager).executeWithoutResult(tx -> {
                var job = jobs.lockNextDue().orElseThrow();
                assertThat(job.getDocumentId()).isEqualTo(first);
                locked.countDown();
                try { assertThat(release.await(5, TimeUnit.SECONDS)).isTrue(); }
                catch (InterruptedException exception) { throw new IllegalStateException(exception); }
            }));
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
            try {
                var claim = worker.claimNext();
                assertThat(claim.documentId()).isEqualTo(second);
            } finally { release.countDown(); }
            holder.get(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void archivedDocumentAndRolledBackCompletionCannotBecomeReady() {
        UUID id = upload();
        var claim = worker.claimNext();
        var section = new KnowledgeIngestionWorker.EmbeddedPage(new ParsedPage("Policy", null),
                new DeterministicMockEmbeddingProvider().embed("Policy").vector());
        db.update("insert into knowledge_chunks(id,document_id,chunk_index,content,embedding) values(?,?,0,'Existing',cast(? as vector))",
                UUID.randomUUID(), id, "[1" + ",0".repeat(767) + "]");
        assertThatThrownBy(() -> worker.complete(claim, List.of(section))).isInstanceOf(RuntimeException.class);
        assertThat(documentState(id)).isEqualTo("PROCESSING");
        assertThat(db.queryForObject("select status from knowledge_ingestion_jobs where document_id=?", String.class, id)).isEqualTo("RUNNING");
        db.update("update knowledge_documents set status='ARCHIVED',published=false,archived_at=now() where id=?", id);
        worker.complete(claim, List.of(section));
        assertThat(documentState(id)).isEqualTo("ARCHIVED");
    }

    @Test
    void jobDeadlineCancelsComputationAndSchedulesRetry() {
        UUID id = upload();
        when(embedding.embed(anyString())).thenAnswer(call -> {
            Thread.sleep(5000);
            return new DeterministicMockEmbeddingProvider().embed("late");
        });
        try (var bounded = new KnowledgeIngestionWorker(jobs, documents, chunks, storage, new PdfBoxDocumentParser(),
                new PlainTextMarkdownParser(), new KnowledgeChunker(), embedding, manager,
                Duration.ofSeconds(30), Duration.ofMillis(50))) {
            bounded.pollAndProcessNextJob();
            assertThat(db.queryForObject("select last_error_code from knowledge_ingestion_jobs where document_id=?", String.class, id)).isEqualTo("AI_PROVIDER_TIMEOUT");
            assertThat(chunkCount(id)).isZero();
        }
    }
}
