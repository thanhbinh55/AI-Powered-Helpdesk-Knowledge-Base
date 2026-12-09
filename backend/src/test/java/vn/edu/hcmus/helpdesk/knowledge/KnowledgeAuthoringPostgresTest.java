package vn.edu.hcmus.helpdesk.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocumentVersion;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeDocumentRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeDocumentVersionRepository;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests authenticated authoring, immutable history and atomic replacement of ingestion jobs. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeAuthoringPostgresTest {
    private static final Path STORAGE = createStorage();
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired JwtTokenProvider tokens;
    @Autowired UserRepository users;
    @Autowired KnowledgeDocumentRepository documents;
    @Autowired KnowledgeApplicationService service;
    @Autowired PlatformTransactionManager manager;
    @SpyBean KnowledgeDocumentVersionRepository versions;
    @MockBean EmbeddingProvider embedding;
    private final List<UUID> userIds = new ArrayList<>();
    private ActorPrincipal admin;
    private String adminToken, agentToken, customerToken;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) { registry.add("app.storage.knowledge-dir", STORAGE::toString); }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-authoring-test-"); }
        catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void accounts() {
        admin = account(UserRole.ADMIN, "Admin Author");
        adminToken = token(admin);
        agentToken = token(account(UserRole.AGENT, "Agent Reader"));
        customerToken = token(account(UserRole.CUSTOMER, "Customer Reader"));
    }

    private ActorPrincipal account(UserRole role, String name) {
        UUID id = UUID.randomUUID();
        userIds.add(id);
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture',?,?)", id, id + "@example.test", name, role.name());
        return new ActorPrincipal(id, id + "@example.test", role, true);
    }

    private String token(ActorPrincipal actor) { return "Bearer " + tokens.generateAccessToken(users.findById(actor.userId()).orElseThrow(), Instant.now()); }

    @AfterEach
    void cleanup() throws Exception {
        db.update("delete from knowledge_document_feedback where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_document_versions where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_chunks where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_ingestion_jobs where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_documents where uploaded_by=?", admin.userId());
        for (UUID id : userIds) db.update("delete from users where id=?", id);
        try (var files = Files.list(STORAGE)) { for (Path file : files.toList()) Files.delete(file); }
    }

    private Map<String, Object> article(String title) {
        return Map.of("title", title, "content", "# TV\nKiểm tra nguồn điện.", "category", " TV ", "tags", List.of(" TV ", "tv", "", " Bảo hành "));
    }

    private ResultActions create(Map<String, Object> body, String token) throws Exception {
        return mvc.perform(post("/api/v1/knowledge/articles").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private ResultActions edit(UUID id, Map<String, Object> body, String token) throws Exception {
        return mvc.perform(put("/api/v1/knowledge/articles/{id}", id).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private UUID createArticle() throws Exception {
        var response = create(article("First title"), adminToken).andExpect(status().isAccepted()).andReturn().getResponse();
        return UUID.fromString(json.readTree(response.getContentAsByteArray()).at("/data/id").asText());
    }

    @Test
    void createsWebArticleSnapshotAndPendingJobWithoutFileOrEmbedding() throws Exception {
        var response = create(article(" TV article "), adminToken).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.title").value("TV article"))
                .andExpect(jsonPath("$.data.status").value("UPLOADED"))
                .andExpect(jsonPath("$.data.published").value(false))
                .andExpect(jsonPath("$.data.category").value("TV"))
                .andExpect(jsonPath("$.data.tags[0]").value("TV"))
                .andExpect(jsonPath("$.data.tags[1]").value("Bảo hành"))
                .andExpect(jsonPath("$.data.tags.length()").value(2))
                .andExpect(jsonPath("$.data.viewCount").value(0))
                .andExpect(jsonPath("$.data.storageKey").doesNotExist())
                .andExpect(jsonPath("$.data.markdownContent").doesNotExist()).andReturn().getResponse();
        UUID id = UUID.fromString(json.readTree(response.getContentAsByteArray()).at("/data/id").asText());
        var row = db.queryForMap("select source_type,markdown_content,current_version,size_bytes,mime_type,storage_key from knowledge_documents where id=?", id);
        assertThat(row).containsEntry("source_type", "WEB_EDITOR").containsEntry("current_version", 1)
                .containsEntry("markdown_content", article("ignored").get("content")).containsEntry("mime_type", "text/markdown");
        assertThat(row.get("size_bytes")).isEqualTo((long) article("ignored").get("content").toString().getBytes(StandardCharsets.UTF_8).length);
        assertThat(row.get("storage_key").toString()).isEqualTo(UUID.fromString(row.get("storage_key").toString()).toString());
        assertThat(db.queryForMap("select status,attempts,max_attempts from knowledge_ingestion_jobs where document_id=?", id))
                .containsEntry("status", "PENDING").containsEntry("attempts", 0).containsEntry("max_attempts", 3);
        assertThat(db.queryForObject("select count(*) from knowledge_document_versions where document_id=? and version_no=1", Integer.class, id)).isEqualTo(1);
        try (var files = Files.list(STORAGE)) { assertThat(files.count()).isZero(); }
        verifyNoInteractions(embedding);
    }

    @Test
    void rejectsUnauthorizedActorsAndValidationErrorsWithoutCreatingRows() throws Exception {
        mvc.perform(post("/api/v1/knowledge/articles").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/knowledge/articles").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(article("Denied"))))
                .andExpect(status().isUnauthorized());
        for (String token : List.of(agentToken, customerToken)) create(article("Denied"), token).andExpect(status().isForbidden());
        List<Map<String, Object>> invalid = new ArrayList<>();
        for (var field : List.of("title", "content", "category", "tags")) {
            var body = new java.util.HashMap<>(article("Valid"));
            body.remove(field);
            invalid.add(body);
        }
        for (var replacement : List.of(Map.entry("title", "x".repeat(201)), Map.entry("content", "x".repeat(360_001)),
                Map.entry("category", "x".repeat(101)), Map.entry("content", "  \n\t"))) {
            var body = new java.util.HashMap<>(article("Valid"));
            body.put(replacement.getKey(), replacement.getValue());
            invalid.add(body);
        }
        invalid.add(Map.of("title", "Valid", "markdownContent", "wrong field", "category", "TV", "tags", List.of()));
        invalid.add(Map.of("title", "Valid", "content", "# TV", "category", "TV", "tags", Arrays.asList("TV", null)));
        invalid.add(Map.of("title", "Valid", "content", "# TV", "category", "TV", "tags", List.of("x".repeat(51))));
        invalid.add(Map.of("title", "Valid", "content", "# TV", "category", "TV", "tags", java.util.Collections.nCopies(21, "tag")));
        for (String field : List.of("title", "content", "category")) {
            var body = new java.util.HashMap<>(article("Valid"));
            body.put(field, "bad\u0000text");
            invalid.add(body);
        }
        invalid.add(Map.of("title", "Valid", "content", "# TV", "category", "TV", "tags", List.of("bad\u0000tag")));
        for (var body : invalid) create(body, adminToken).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        mvc.perform(post("/api/v1/knowledge/articles").header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/knowledge/articles").header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/knowledge/articles").header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"TV\",\"content\":\"# TV\",\"category\":\"TV\",\"tags\":{}}"))
                .andExpect(status().isBadRequest());
        db.update("update users set enabled=false where id=?", admin.userId());
        create(article("Disabled"), adminToken).andExpect(status().isForbidden());
        assertThat(db.queryForObject("select count(*) from knowledge_documents where uploaded_by=?", Integer.class, admin.userId())).isZero();
        verifyNoInteractions(embedding);
    }

    @Test
    void editingCancelsOldLeasePreservesBudgetAndCreatesANewVersionJob() throws Exception {
        UUID id = createArticle();
        UUID oldJob = db.queryForObject("select id from knowledge_ingestion_jobs where document_id=?", UUID.class, id);
        db.update("update knowledge_documents set status='PROCESSING' where id=?", id);
        db.update("update knowledge_ingestion_jobs set status='RUNNING',attempts=2,lease_token=?,locked_until=now()+interval '1 minute' where id=?", UUID.randomUUID(), oldJob);
        var editor = account(UserRole.ADMIN, "Người soạn thứ hai");
        var edited = new java.util.HashMap<>(article("Second title"));
        edited.put("content", "# HDMI\nNội dung phiên bản hai.");
        edited.put("category", " Điện thoại ");
        edit(id, edited, token(editor)).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.title").value("Second title"))
                .andExpect(jsonPath("$.data.category").value("Điện thoại"))
                .andExpect(jsonPath("$.data.published").value(false));
        assertThat(db.queryForMap("select status,attempts,lease_token,locked_until,last_error_code from knowledge_ingestion_jobs where id=?", oldJob))
                .containsEntry("status", "FAILED").containsEntry("attempts", 2).containsEntry("lease_token", null)
                .containsEntry("locked_until", null).containsEntry("last_error_code", "DOCUMENT_UPDATED");
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs where document_id=? and status='PENDING' and attempts=0", Integer.class, id)).isEqualTo(1);
        assertThat(db.queryForObject("select current_version from knowledge_documents where id=?", Integer.class, id)).isEqualTo(2);
        var history = json.readTree(mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", adminToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray()).get("data");
        assertThat(history.size()).isEqualTo(2);
        assertThat(history.get(0).get("versionNumber").asInt()).isEqualTo(2);
        assertThat(history.get(0).get("createdByName").asText()).isEqualTo("Người soạn thứ hai");
        assertThat(history.get(0).get("content").asText()).isEqualTo(edited.get("content"));
        assertThat(history.get(1).get("title").asText()).isEqualTo("First title");
        assertThat(history.get(1).get("content").asText()).isEqualTo(article("ignored").get("content"));
        assertThat(db.queryForObject("select markdown_content from knowledge_documents where id=?", String.class, id)).isEqualTo(edited.get("content"));
        for (JsonNode version : history) {
            assertThat(version.size()).isEqualTo(5);
            assertThat(version.has("content")).isTrue();
            assertThat(version.get("createdAt").asText()).isNotBlank();
            assertThat(version.has("markdownContent")).isFalse();
        }
        verifyNoInteractions(embedding);
    }

    @Test
    void publishedArticleEditBecomesUnpublishedAndHistoryRespectsRoleAndVisibility() throws Exception {
        UUID id = createArticle();
        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", agentToken)).andExpect(status().isNotFound());
        db.update("update knowledge_documents set status='READY' where id=?", id);
        db.update("update knowledge_ingestion_jobs set status='COMPLETED',attempts=1 where document_id=?", id);
        UUID retainedChunk = UUID.randomUUID();
        db.update("insert into knowledge_chunks(id,document_id,chunk_index,content,embedding) values(?,?,0,'Original chunk',cast(? as vector))",
                retainedChunk, id, "[1" + ",0".repeat(767) + "]");
        service.publish(admin, id);
        db.update("update knowledge_documents set view_count=7 where id=?", id);
        db.update("insert into knowledge_document_feedback(document_id,user_id,helpful) values(?,?,true)", id, admin.userId());
        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", agentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].versionNumber").value(1));
        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", customerToken)).andExpect(status().isForbidden());
        for (String token : List.of(agentToken, customerToken)) edit(id, article("Denied"), token).andExpect(status().isForbidden());
        edit(id, article("New unpublished title"), adminToken).andExpect(status().isAccepted()).andExpect(jsonPath("$.data.status").value("UPLOADED"));
        assertThat(db.queryForObject("select published from knowledge_documents where id=?", Boolean.class, id)).isFalse();
        assertThat(db.queryForObject("select view_count from knowledge_documents where id=?", Long.class, id)).isEqualTo(7);
        assertThat(db.queryForObject("select count(*) from knowledge_document_feedback where document_id=?", Integer.class, id)).isEqualTo(1);
        assertThat(db.queryForObject("select content from knowledge_chunks where id=?", String.class, retainedChunk)).isEqualTo("Original chunk");
        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", agentToken)).andExpect(status().isNotFound());
        service.archive(admin, id);
        edit(id, article("Cannot revive"), adminToken).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void cannotConvertUploadsIntoArticlesOrCreateVersionsForMissingDocuments() throws Exception {
        UUID id = service.uploadDocument(admin, "Internal upload", new MockMultipartFile("file", "policy.md", "text/markdown", "# Internal".getBytes(StandardCharsets.UTF_8))).id();
        edit(id, article("Do not convert"), adminToken).andExpect(status().isNotFound());
        edit(UUID.randomUUID(), article("Missing"), adminToken).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", adminToken)).andExpect(status().isNotFound());
        assertThat(db.queryForObject("select source_type from knowledge_documents where id=?", String.class, id)).isEqualTo("UPLOAD");
        assertThat(db.queryForObject("select count(*) from knowledge_document_versions where document_id=?", Integer.class, id)).isZero();
    }

    @Test
    void createRollsBackAnAlreadyFlushedDocumentWhenSavingHistoryFails() throws Exception {
        failVersionSaveAfterFlush();
        create(article("Rollback create"), adminToken).andExpect(status().isInternalServerError());
        assertThat(db.queryForObject("select count(*) from knowledge_documents where uploaded_by=?", Integer.class, admin.userId())).isZero();
        assertThat(db.queryForObject("select count(*) from knowledge_document_versions where edited_by=?", Integer.class, admin.userId())).isZero();
        verifyNoInteractions(embedding);
    }

    @Test
    void updateRollsBackContentVersionAndLeaseCancellationWhenHistoryFails() throws Exception {
        UUID id = createArticle();
        String before = db.queryForObject("select to_jsonb(d)::text from knowledge_documents d where id=?", String.class, id);
        var job = db.queryForMap("select * from knowledge_ingestion_jobs where document_id=?", id);
        failVersionSaveAfterFlush();
        edit(id, article("Rollback update"), adminToken).andExpect(status().isInternalServerError());
        assertThat(db.queryForObject("select to_jsonb(d)::text from knowledge_documents d where id=?", String.class, id)).isEqualTo(before);
        assertThat(db.queryForMap("select * from knowledge_ingestion_jobs where document_id=?", id)).isEqualTo(job);
        assertThat(db.queryForObject("select count(*) from knowledge_document_versions where document_id=?", Integer.class, id)).isEqualTo(1);
    }

    /** Forces a real SQL write before injecting a history failure to verify transaction rollback. */
    private void failVersionSaveAfterFlush() {
        doAnswer(call -> { documents.flush(); throw new IllegalStateException("fixture history failure"); })
                .when(versions).save(any(KnowledgeDocumentVersion.class));
    }

    @Test
    void concurrentEditAndArchiveCannotReviveTheArticleOrLeaveAnActiveJob() throws Exception {
        UUID id = createArticle();
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var editing = executor.submit(() -> {
                ready.countDown();
                assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                return edit(id, article("Racing edit"), adminToken).andReturn().getResponse().getStatus();
            });
            var archiving = executor.submit(() -> {
                ready.countDown();
                assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                return mvc.perform(post("/api/v1/knowledge/documents/{id}/archive", id).header("Authorization", adminToken))
                        .andReturn().getResponse().getStatus();
            });
            try { assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue(); }
            finally { start.countDown(); }
            assertThat(editing.get(5, TimeUnit.SECONDS)).isIn(202, 409);
            assertThat(archiving.get(5, TimeUnit.SECONDS)).isEqualTo(200);
        }
        assertThat(db.queryForMap("select status,published from knowledge_documents where id=?", id))
                .containsEntry("status", "ARCHIVED").containsEntry("published", false);
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs where document_id=? and status in ('PENDING','RUNNING')", Integer.class, id)).isZero();
    }

    @Test
    void concurrentEditsWaitForTheLifecycleLockAndKeepAllVersionsWithOneActiveJob() throws Exception {
        UUID id = createArticle();
        var held = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(3)) {
            var holder = executor.submit(() -> new TransactionTemplate(manager).executeWithoutResult(tx -> {
                db.queryForObject("select 1 from pg_advisory_xact_lock(hashtextextended('knowledge-document:' || cast(? as text),0))", Integer.class, id);
                held.countDown();
                try { assertThat(release.await(10, TimeUnit.SECONDS)).isTrue(); }
                catch (InterruptedException exception) { Thread.currentThread().interrupt(); throw new IllegalStateException(exception); }
            }));
            assertThat(held.await(5, TimeUnit.SECONDS)).isTrue();
            var first = executor.submit(() -> edit(id, article("Concurrent A"), adminToken).andReturn().getResponse().getStatus());
            var second = executor.submit(() -> edit(id, article("Concurrent B"), adminToken).andReturn().getResponse().getStatus());
            try {
                await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(db.queryForObject(
                        "select count(*) from pg_locks where locktype='advisory' and not granted and database=(select oid from pg_database where datname=current_database())", Integer.class)).isGreaterThanOrEqualTo(2));
                assertThat(db.queryForObject("select current_version from knowledge_documents where id=?", Integer.class, id)).isEqualTo(1);
            } finally { release.countDown(); }
            holder.get(5, TimeUnit.SECONDS);
            assertThat(List.of(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS))).containsExactly(202, 202);
        }
        assertThat(db.queryForObject("select current_version from knowledge_documents where id=?", Integer.class, id)).isEqualTo(3);
        assertThat(db.queryForList("select version_no from knowledge_document_versions where document_id=? order by version_no", Integer.class, id)).containsExactly(1, 2, 3);
        assertThat(db.queryForList("select title from knowledge_document_versions where document_id=? and version_no>1", String.class, id)).containsExactlyInAnyOrder("Concurrent A", "Concurrent B");
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs where document_id=?", Integer.class, id)).isEqualTo(3);
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs where document_id=? and status in ('PENDING','RUNNING')", Integer.class, id)).isEqualTo(1);
        verifyNoInteractions(embedding);
    }

    @Test
    void enforcesOptionalExpectedVersionAndHidesNeverPublishedDraftsFromAgents() throws Exception {
        UUID id = createArticle();
        var matchingEdit = new java.util.HashMap<>(article("Second published title"));
        matchingEdit.put("expectedVersion", 1);
        edit(id, matchingEdit, adminToken).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.currentVersion").value(2));

        var staleEdit = new java.util.HashMap<>(article("Stale edit"));
        staleEdit.put("expectedVersion", 1);
        edit(id, staleEdit, adminToken).andExpect(status().isConflict());

        db.update("update knowledge_documents set status='READY' where id=?", id);
        db.update("update knowledge_ingestion_jobs set status='COMPLETED',attempts=1 where document_id=?", id);
        service.publish(admin, id);

        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].versionNumber").value(2))
                .andExpect(jsonPath("$.data[0].title").value("Second published title"));

        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }
}
