package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeArticleRequest;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.port.DocumentParserPort.ParsedPage;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Exercises DB-backed source snapshots, version guards, reader ordinals and file reconciliation. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeArticleIngestionPostgresTest {
    private static final String ORIGINAL = "# Warranty\nOriginal warranty\n## HDMI\nOriginal sound";
    private static final String REVISED = "# Power\nNew power procedure\n## HDMI\nNew HDMI procedure";
    private static final Path STORAGE = createStorage();
    @Autowired KnowledgeIngestionWorker worker;
    @Autowired KnowledgeApplicationService service;
    @Autowired KnowledgeIngestionJobRepository jobs;
    @Autowired KnowledgeDocumentRepository documents;
    @Autowired KnowledgeChunkRepository chunks;
    @Autowired KnowledgeStorageMaintenance maintenance;
    @Autowired PlatformTransactionManager manager;
    @Autowired JdbcTemplate db;
    @SpyBean LocalPrivateFileStorageAdapter storage;
    @MockBean EmbeddingProvider embedding;
    private ActorPrincipal admin;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) { registry.add("app.storage.knowledge-dir", STORAGE::toString); }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-article-ingestion-test-"); }
        catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void setup() {
        UUID id = UUID.randomUUID();
        admin = new ActorPrincipal(id, id + "@example.test", UserRole.ADMIN, true);
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture','Author','ADMIN')", id, admin.email());
        when(embedding.embed(anyString())).thenAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new EmbeddingResult("test-768", 768, vector(1, 0));
        });
    }

    @AfterEach
    void cleanup() throws Exception {
        db.update("delete from knowledge_document_feedback where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_document_versions where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_chunks where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_ingestion_jobs where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_documents where uploaded_by=?", admin.userId());
        db.update("delete from users where id=?", admin.userId());
        try (var files = Files.list(STORAGE)) { for (Path file : files.toList()) Files.delete(file); }
    }

    private KnowledgeArticleRequest body(String content) { return new KnowledgeArticleRequest("TV article", content, "TV", List.of("TV")); }
    private UUID article() { return service.createArticle(admin, body(ORIGINAL)).id(); }
    private String documentSnapshot(UUID id) { return db.queryForObject("select to_jsonb(d)::text from knowledge_documents d where id=?", String.class, id); }

    private List<Map<String, Object>> sections(UUID id, int version) {
        return db.queryForList("select id,chunk_index,document_version,page_number,content,embedding::text,created_at from knowledge_chunks "
                + "where document_id=? and document_version=? order by chunk_index", id, version);
    }

    private KnowledgeIngestionWorker anotherWorker() {
        return new KnowledgeIngestionWorker(jobs, documents, chunks, storage, new PdfBoxDocumentParser(),
                new PlainTextMarkdownParser(), new KnowledgeChunker(), embedding, manager,
                Duration.ofSeconds(120), Duration.ofSeconds(60));
    }

    /** Uses an isolated axis so legacy fixture vectors cannot win these controlled ranking tests. */
    private static float[] vector(float first, float second) {
        float[] value = new float[768];
        value[700] = first;
        value[701] = second;
        return value;
    }

    @Test
    void ingestsAndReindexesWebContentWithoutReadingFilesAndKeepsCurrentOrdinals() throws Exception {
        UUID id = article();
        worker.pollAndProcessNextJob();
        assertThat(service.getDocument(admin, id).status().name()).isEqualTo("READY");
        assertThat(service.getDocument(admin, id).published()).isFalse();
        var originals = sections(id, 1);
        assertThat(originals).hasSize(2);
        service.publish(admin, id);
        service.updateArticle(admin, id, body(REVISED));
        assertThat(service.getDocumentDetail(admin, id, 0, 1).chunkCount()).isZero();
        worker.pollAndProcessNextJob();
        assertThat(service.getDocument(admin, id).status().name()).isEqualTo("READY");
        assertThat(service.getDocument(admin, id).published()).isFalse();
        var revised = sections(id, 2);
        assertThat(revised).extracting(row -> row.get("chunk_index")).containsExactly(2, 3);
        assertThat(sections(id, 1)).isEqualTo(originals);
        assertThat(revised).allSatisfy(row -> assertThat(row.get("page_number")).isNull());
        var secondPage = service.getDocumentDetail(admin, id, 1, 1);
        assertThat(secondPage.chunkCount()).isEqualTo(2);
        assertThat(secondPage.chunkPage().totalPages()).isEqualTo(2);
        assertThat(secondPage.chunks()).singleElement().satisfies(section -> {
            assertThat(section.chunkIndex()).isEqualTo(1);
            assertThat(section.content()).contains("New HDMI procedure");
        });
        worker.pollAndProcessNextJob();
        verify(embedding, times(4)).embed(anyString());
        service.publish(admin, id);
        db.update("update knowledge_chunks set embedding=cast(? as vector) where document_id=? and document_version=2 and chunk_index=2",
                Arrays.toString(vector(0.8f, 0.6f)), id);
        assertThat(service.search("TV", admin, 20, 0.72)).hasSize(2).allSatisfy(chunk -> assertThat(chunk.documentId()).isEqualTo(id));
        assertThat(service.search("HDMI", admin, 1, 0.9)).singleElement().satisfies(chunk -> {
            assertThat(chunk.chunkId()).isEqualTo(revised.get(1).get("id"));
            assertThat(chunk.chunkIndex()).isEqualTo(1);
        });
        verify(storage, never()).read(anyString());
        verify(storage, never()).store(anyString(), any());
        try (var files = Files.list(STORAGE)) { assertThat(files.count()).isZero(); }
    }

    @Test
    void aVersionMismatchRejectsCompletionAndFailureEvenWhenTheLeaseIsStillValid() {
        UUID id = article();
        var claim = worker.claimNext();
        assertThat(claim.documentVersion()).isEqualTo(1);
        assertThat(claim.markdownContent()).isEqualTo(ORIGINAL);
        db.update("update knowledge_documents set current_version=2,markdown_content=? where id=?", REVISED, id);
        String document = documentSnapshot(id);
        var job = db.queryForMap("select * from knowledge_ingestion_jobs where id=?", claim.jobId());
        var section = new KnowledgeIngestionWorker.EmbeddedPage(new ParsedPage("Obsolete content", null), vector(1, 0));
        worker.complete(claim, List.of(section));
        worker.fail(claim, "OLD_VERSION_FAILURE", true);
        assertThat(documentSnapshot(id)).isEqualTo(document);
        assertThat(db.queryForMap("select * from knowledge_ingestion_jobs where id=?", claim.jobId())).isEqualTo(job);
        assertThat(sections(id, 1)).isEmpty();
        assertThat(sections(id, 2)).isEmpty();
    }

    @Test
    void aWorkerComputingTheOldSnapshotCannotOverwriteACompletedNewVersion() throws Exception {
        UUID id = article();
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var inputs = new ConcurrentLinkedQueue<String>();
        doAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            String text = call.getArgument(0);
            inputs.add(text);
            if (text.startsWith("# Warranty")) {
                entered.countDown();
                assertThat(release.await(10, TimeUnit.SECONDS)).isTrue();
            }
            return new EmbeddingResult("test-768", 768, vector(1, 0));
        }).when(embedding).embed(anyString());
        try (var replacement = anotherWorker(); var executor = Executors.newSingleThreadExecutor()) {
            var oldRun = executor.submit(worker::pollAndProcessNextJob);
            List<Map<String, Object>> winner;
            String document;
            try {
                assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();
                service.updateArticle(admin, id, body(REVISED));
                replacement.pollAndProcessNextJob();
                assertThat(service.getDocument(admin, id).status().name()).isEqualTo("READY");
                winner = sections(id, 2);
                document = documentSnapshot(id);
            } finally { release.countDown(); }
            oldRun.get(5, TimeUnit.SECONDS);
            assertThat(documentSnapshot(id)).isEqualTo(document);
            assertThat(sections(id, 2)).isEqualTo(winner).hasSize(2);
            assertThat(sections(id, 1)).isEmpty();
        }
        assertThat(inputs).containsExactlyInAnyOrder("# Warranty\nOriginal warranty", "## HDMI\nOriginal sound",
                "# Power\nNew power procedure", "## HDMI\nNew HDMI procedure");
    }

    @Test
    void lateCompletionAndFailureDoNotChangeTheWinningJobOrChunks() {
        UUID id = article();
        var obsolete = worker.claimNext();
        service.updateArticle(admin, id, body(REVISED));
        worker.pollAndProcessNextJob();
        String document = documentSnapshot(id);
        var winner = sections(id, 2);
        var jobStates = db.queryForList("select * from knowledge_ingestion_jobs where document_id=? order by created_at,id", id);
        var oldSection = new KnowledgeIngestionWorker.EmbeddedPage(new ParsedPage("Obsolete result", null), vector(1, 0));
        worker.complete(obsolete, List.of(oldSection));
        worker.fail(obsolete, "STALE_FAILURE", true);
        worker.complete(obsolete, List.of(oldSection));
        assertThat(service.getDocument(admin, id).status().name()).isEqualTo("READY");
        assertThat(documentSnapshot(id)).isEqualTo(document);
        assertThat(sections(id, 2)).isEqualTo(winner).hasSize(2);
        assertThat(db.queryForList("select * from knowledge_ingestion_jobs where document_id=? order by created_at,id", id)).isEqualTo(jobStates);
    }

    @Test
    void orphanMaintenanceProtectsOnlyRealUploadFilesAndLeavesTheWebSourceInTheDatabase() throws Exception {
        UUID web = article();
        UUID upload = service.uploadDocument(admin, "Uploaded", new MockMultipartFile("file", "policy.md", "text/markdown",
                "# Internal source".getBytes(StandardCharsets.UTF_8))).id();
        String webKey = db.queryForObject("select storage_key from knowledge_documents where id=?", String.class, web);
        String uploadKey = db.queryForObject("select storage_key from knowledge_documents where id=?", String.class, upload);
        assertThat(documents.findStorageKeys()).contains(uploadKey).doesNotContain(webKey).doesNotContainNull();
        Path orphan = STORAGE.resolve(webKey), referenced = STORAGE.resolve(uploadKey), recent = STORAGE.resolve(UUID.randomUUID().toString());
        Files.writeString(orphan, "Unreferenced leftover");
        Files.writeString(recent, "Recent source");
        Files.setLastModifiedTime(orphan, FileTime.from(Instant.EPOCH));
        Files.setLastModifiedTime(referenced, FileTime.from(Instant.EPOCH));
        maintenance.removeOrphans();
        assertThat(orphan).doesNotExist();
        assertThat(referenced).exists();
        assertThat(recent).exists();
        assertThat(db.queryForObject("select markdown_content from knowledge_documents where id=?", String.class, web)).isEqualTo(ORIGINAL);
    }
}
