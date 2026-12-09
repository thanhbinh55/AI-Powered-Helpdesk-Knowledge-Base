package vn.edu.hcmus.helpdesk.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeArticleRequest;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeChunkRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeDocumentRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionWorker;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifies real HTTP/DB visibility, literal ledger filters and atomic reader metrics. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeReadPostgresTest {
    private static final String CONTENT = "# Nguồn TV\nKiểm tra nguồn điện.\n## HDMI\nKiểm tra âm thanh.";
    private static final Path STORAGE = createStorage();
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired JwtTokenProvider tokens;
    @Autowired UserRepository users;
    @Autowired KnowledgeApplicationService service;
    @Autowired KnowledgeIngestionWorker worker;
    @Autowired KnowledgeDocumentRepository documents;
    @Autowired PlatformTransactionManager manager;
    @SpyBean KnowledgeChunkRepository chunks;
    @MockBean EmbeddingProvider embedding;
    private ActorPrincipal admin, agent, customer, otherCustomer;
    private String prefix;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) { registry.add("app.storage.knowledge-dir", STORAGE::toString); }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-read-test-"); }
        catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void setup() {
        admin = account(UserRole.ADMIN);
        agent = account(UserRole.AGENT);
        customer = account(UserRole.CUSTOMER);
        otherCustomer = account(UserRole.CUSTOMER);
        prefix = "KBREAD-" + UUID.randomUUID().toString().substring(0, 8);
        when(embedding.embed(anyString())).thenAnswer(call -> {
            float[] vector = new float[768];
            vector[700] = 1;
            return new EmbeddingResult("test-768", 768, vector);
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

    private UUID article(String title, String category, List<String> tags) {
        return service.createArticle(admin, new KnowledgeArticleRequest(prefix + title, CONTENT, category, tags)).id();
    }

    private UUID publishedArticle() {
        UUID id = article(" TV", "TV", List.of("HDMI", "Bảo hành"));
        worker.pollAndProcessNextJob();
        service.publish(admin, id);
        clearInvocations(embedding);
        return id;
    }

    private long views(UUID id) { return db.queryForObject("select view_count from knowledge_documents where id=?", Long.class, id); }
    private JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray()).get("data");
    }
    private ResultActions detail(UUID id, ActorPrincipal actor) throws Exception {
        return mvc.perform(get("/api/v1/knowledge/documents/{id}", id).header("Authorization", token(actor)));
    }

    @AfterEach
    void cleanup() throws Exception {
        db.update("delete from knowledge_document_feedback where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_document_versions where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_chunks where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_ingestion_jobs where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_documents where uploaded_by=?", admin.userId());
        for (var actor : List.of(admin, agent, customer, otherCustomer)) db.update("delete from users where id=?", actor.userId());
        try (var files = Files.list(STORAGE)) { for (Path file : files.toList()) Files.delete(file); }
    }

    @Test
    void filtersTheLedgerWithAndSemanticsAndStablePagination() throws Exception {
        UUID first = article(" A", "TV", List.of("HDMI", "Bảo hành"));
        UUID second = article(" B", "TV", List.of("HDMI"));
        article(" C", "TV", List.of("Nguồn"));
        article(" D", "Điện thoại", List.of("HDMI"));
        db.update("update knowledge_documents set status='READY',created_at='2026-12-01T00:00:00Z' where id in (?,?)", first, second);
        var expected = db.queryForList("select id::text from knowledge_documents where id in (?,?) order by id", String.class, first, second);
        for (int page = 0; page < 2; page++) {
            mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin))
                            .param("category", " tv ").param("tag", " hdmi ").param("status", "READY")
                            .param("q", prefix.toLowerCase(Locale.ROOT)).param("page", Integer.toString(page)).param("size", "1"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(2))
                    .andExpect(jsonPath("$.page.totalPages").value(2)).andExpect(jsonPath("$.page.number").value(page))
                    .andExpect(jsonPath("$.data[0].id").value(expected.get(page)))
                    .andExpect(jsonPath("$.data[0].category").value("TV")).andExpect(jsonPath("$.data[0].viewCount").value(0));
        }
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param("q", prefix)
                        .param("category", " ").param("tag", "").param("status", " "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(4));
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param("q", prefix).param("tag", "Missing"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(0)).andExpect(jsonPath("$.page.totalElements").value(0));
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param("q", prefix)
                        .param("category", "TV").param("tag", "HDMI").param("status", "READY").param("page", "2").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(0)).andExpect(jsonPath("$.page.totalElements").value(2));
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param("q", " "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void treatsSearchWildcardsAsLiteralTextAndValidatesFiltersBeforeSql() throws Exception {
        UUID literal = article(" 100%_!", "TV", List.of());
        article(" 100abc", "TV", List.of());
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param("q", prefix + " 100%_!"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(literal.toString()));
        db.update("update knowledge_documents set original_filename=? where id=?", prefix + "manual.md", literal);
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param("q", prefix + "manual"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param("q", "' OR 1=1 --"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(0));
        for (var invalid : Map.of("status", "UNKNOWN", "category", "c".repeat(101), "tag", "t".repeat(51), "q", "q".repeat(4001)).entrySet()) {
            mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param(invalid.getKey(), invalid.getValue()))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        }
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(admin)).param("q", "bad\u0000query"))
                .andExpect(status().isBadRequest());
        assertThat(views(literal)).isZero();
    }

    @Test
    void exposesMarkdownAndActorSpecificVotesAtTheDetailRootWithoutChangingContentTimestamps() throws Exception {
        UUID id = publishedArticle();
        var timestamps = db.queryForMap("select created_at,updated_at,published_at from knowledge_documents where id=?", id);
        var empty = data(detail(id, admin));
        assertThat(empty.get("content").asText()).isEqualTo(CONTENT);
        assertThat(empty.get("helpfulCount").asLong()).isZero();
        assertThat(empty.get("notHelpfulCount").asLong()).isZero();
        assertThat(empty.get("myVote").isNull()).isTrue();
        assertThat(empty.get("currentVersion").asInt()).isEqualTo(1);
        for (var vote : Map.of(customer.userId(), true, otherCustomer.userId(), false, agent.userId(), true).entrySet()) {
            db.update("insert into knowledge_document_feedback(document_id,user_id,helpful,updated_at) values(?,?,?,now())", id, vote.getKey(), vote.getValue());
        }
        for (var actor : List.of(admin, customer, otherCustomer, agent)) {
            var body = data(detail(id, actor));
            assertThat(body.get("helpfulCount").asLong()).isEqualTo(2);
            assertThat(body.get("notHelpfulCount").asLong()).isEqualTo(1);
            if (actor.isAdmin()) {
                assertThat(body.get("myVote").isNull()).isTrue();
                assertThat(body.get("chunkCount").asLong()).isEqualTo(2);
                assertThat(body.has("uploadedBy")).isTrue();
            } else if (actor.isAgent()) {
                assertThat(body.get("myVote").asBoolean()).isTrue();
                assertThat(body.get("chunkCount").asLong()).isEqualTo(2);
                for (String adminOnly : List.of("uploadedBy", "attempts", "maxAttempts", "failureCode", "archivedAt")) {
                    assertThat(body.has(adminOnly)).as(adminOnly).isFalse();
                }
            } else {
                assertThat(body.get("myVote").asBoolean()).isEqualTo(!actor.equals(otherCustomer));
                var fields = new HashSet<String>();
                body.fieldNames().forEachRemaining(fields::add);
                assertThat(fields).containsExactlyInAnyOrder("id", "title", "content", "category", "tags",
                        "viewCount", "updatedAt", "helpfulCount", "notHelpfulCount", "myVote");
            }
            for (String hidden : List.of("document", "votes", "markdownContent", "storageKey", "contentHash", "embedding", "editedBy")) {
                assertThat(body.has(hidden)).as(hidden).isFalse();
            }
        }
        // Admin reads do not inflate viewCount; only customer/otherCustomer/agent reads with chunkPage == 0 count.
        assertThat(views(id)).isEqualTo(3);
        mvc.perform(get("/api/v1/knowledge/documents/{id}", id).param("chunkPage", "1").param("chunkSize", "1")
                .header("Authorization", token(agent))).andExpect(status().isOk());
        assertThat(views(id)).isEqualTo(3);
        service.getDocument(admin, id);
        service.listVersions(admin, id);
        assertThat(views(id)).isEqualTo(3);
        assertThat(db.queryForMap("select created_at,updated_at,published_at from knowledge_documents where id=?", id)).isEqualTo(timestamps);
        verifyNoInteractions(embedding);
    }

    @Test
    void enforcesBothVisibilityAxesAndNeverExposesUploadsToCustomers() throws Exception {
        for (boolean web : List.of(true, false)) {
            for (String state : List.of("UPLOADED", "PROCESSING", "FAILED", "READY", "READY_PUBLIC", "ARCHIVED")) {
                UUID id = web ? article(" " + state, "TV", List.of()) : service.uploadDocument(admin, prefix,
                        new MockMultipartFile("file", "policy.md", "text/markdown", "# Internal policy".getBytes(StandardCharsets.UTF_8))).id();
                boolean published = List.of("PROCESSING", "FAILED", "READY_PUBLIC").contains(state);
                db.update("update knowledge_documents set status=?,published=?,archived_at=case when ? then now() else null end where id=?",
                        state.equals("READY_PUBLIC") ? "READY" : state, published, state.equals("ARCHIVED"), id);
                long expectedViews = 0;
                for (var actor : List.of(admin, agent, customer)) {
                    boolean allowed = actor.isAdmin() || (state.equals("READY_PUBLIC") && (actor.isAgent() || web));
                    detail(id, actor).andExpect(allowed ? status().isOk() : status().isNotFound());
                    if (allowed && !actor.isAdmin() && state.equals("READY_PUBLIC")) expectedViews++;
                    assertThat(views(id)).isEqualTo(expectedViews);
                }
                if (!web) assertThat(data(detail(id, admin)).get("content").isNull()).isTrue();
            }
        }
    }

    @Test
    void concurrentDetailRequestsCountEverySuccessfulReadExactlyOnce() throws Exception {
        UUID id = publishedArticle();
        var timestamps = db.queryForMap("select updated_at,published_at from knowledge_documents where id=?", id);
        String auth = token(customer);
        var ready = new CountDownLatch(6);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(6)) {
            var requests = new ArrayList<Future<Long>>();
            for (int index = 0; index < 12; index++) requests.add(executor.submit(() -> {
                ready.countDown();
                assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                return data(mvc.perform(get("/api/v1/knowledge/documents/{id}", id).header("Authorization", auth))).get("viewCount").asLong();
            }));
            try { assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue(); }
            finally { start.countDown(); }
            var counters = new ArrayList<Long>();
            for (var request : requests) counters.add(request.get(15, TimeUnit.SECONDS));
            assertThat(counters).containsExactlyInAnyOrderElementsOf(java.util.stream.LongStream.rangeClosed(1, 12).boxed().toList());
        }
        assertThat(views(id)).isEqualTo(12);
        assertThat(db.queryForMap("select updated_at,published_at from knowledge_documents where id=?", id)).isEqualTo(timestamps);
        assertThat(db.queryForObject("select count(*) from knowledge_document_versions where document_id=?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void deniedAndInvalidReadsDoNotCountAndTheLedgerAndHistoryStayStaffOnly() throws Exception {
        UUID id = publishedArticle();
        mvc.perform(get("/api/v1/knowledge/documents/{id}", id)).andExpect(status().isUnauthorized());
        detail(UUID.randomUUID(), customer).andExpect(status().isNotFound());
        for (var invalid : Map.of("chunkPage", "-1", "chunkSize", "101").entrySet()) {
            mvc.perform(get("/api/v1/knowledge/documents/{id}", id).header("Authorization", token(admin)).param(invalid.getKey(), invalid.getValue()))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/v1/knowledge/documents/{id}", id).header("Authorization", token(admin)).param("chunkPage", "invalid"))
                .andExpect(status().isBadRequest());
        String disabledToken = token(customer);
        db.update("update users set enabled=false where id=?", customer.userId());
        mvc.perform(get("/api/v1/knowledge/documents/{id}", id).header("Authorization", disabledToken)).andExpect(status().isForbidden());
        for (var actor : List.of(agent, otherCustomer)) mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", token(actor)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/knowledge/documents/{id}/versions", id).header("Authorization", token(otherCustomer))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/knowledge/search").header("Authorization", token(otherCustomer)).param("q", "TV")).andExpect(status().isForbidden());
        assertThat(views(id)).isZero();
        verifyNoInteractions(embedding);
    }

    @Test
    void aDetailFailureDoesNotIncrementTheViewCounter() throws Exception {
        UUID id = publishedArticle();
        doAnswer(call -> {
            throw new IllegalStateException("Fixture read failure");
        }).when(chunks).findByDocumentIdAndDocumentVersion(eq(id), anyInt(), any(Pageable.class));
        detail(id, agent).andExpect(status().isInternalServerError());
        assertThat(views(id)).isZero();
    }

    @Test
    void anOldCustomerLinkStopsWorkingAsSoonAsTheArticleIsEditedOrArchived() throws Exception {
        UUID id = publishedArticle();
        detail(id, customer).andExpect(status().isOk());
        service.updateArticle(admin, id, new KnowledgeArticleRequest("Revised", "# Revised\nNew source", "TV", List.of()));
        detail(id, customer).andExpect(status().isNotFound());
        worker.pollAndProcessNextJob();
        detail(id, customer).andExpect(status().isNotFound());
        service.publish(admin, id);
        var current = data(detail(id, customer));
        assertThat(current.get("content").asText()).isEqualTo("# Revised\nNew source");
        assertThat(current.has("chunks")).isFalse();
        var agentCurrent = data(detail(id, agent));
        assertThat(agentCurrent.get("chunkCount").asLong()).isEqualTo(1);
        assertThat(agentCurrent.get("chunks").get(0).get("chunkIndex").asInt()).isZero();
        service.archive(admin, id);
        detail(id, customer).andExpect(status().isNotFound());
        assertThat(views(id)).isEqualTo(3);
    }

    @Test
    void concurrentDetailReadUsesForShareAndDoesNotBlockAiSourceLock() throws Exception {
        UUID id = publishedArticle();
        var held = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var reader = executor.submit(() -> new TransactionTemplate(manager).execute(status -> {
                documents.lockForRead(id);
                held.countDown();
                try {
                    assertThat(release.await(10, TimeUnit.SECONDS)).isTrue();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ex);
                }
                return true;
            }));
            assertThat(held.await(5, TimeUnit.SECONDS)).isTrue();
            var aiLock = executor.submit(() -> new TransactionTemplate(manager).execute(status -> {
                documents.lockForSources(List.of(id));
                return true;
            }));
            assertThat(aiLock.get(1, TimeUnit.SECONDS)).isTrue();
            var detailCall = executor.submit(() -> mvc.perform(get("/api/v1/knowledge/documents/{id}", id)
                    .param("chunkPage", "1").param("chunkSize", "1")
                    .header("Authorization", token(agent))).andReturn().getResponse().getStatus());
            assertThat(detailCall.get(2, TimeUnit.SECONDS)).isEqualTo(200);
            release.countDown();
            assertThat(reader.get(5, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void aCustomerReadWaitingForArchiveRechecksVisibilityAfterTheArchiveCommits() throws Exception {
        UUID id = publishedArticle();
        String auth = token(customer);
        var archived = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var archive = executor.submit(() -> new TransactionTemplate(manager).executeWithoutResult(transaction -> {
                service.archive(admin, id);
                documents.flush();
                archived.countDown();
                try { assertThat(release.await(10, TimeUnit.SECONDS)).isTrue(); }
                catch (InterruptedException exception) { throw new IllegalStateException(exception); }
            }));
            Future<Integer> read;
            try {
                assertThat(archived.await(5, TimeUnit.SECONDS)).isTrue();
                read = executor.submit(() -> mvc.perform(get("/api/v1/knowledge/documents/{id}", id).header("Authorization", auth))
                        .andReturn().getResponse().getStatus());
                await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(db.queryForObject("""
                        select count(*) from pg_locks l join pg_stat_activity a on a.pid=l.pid
                        where not l.granted and l.locktype='transactionid' and a.datname=current_database()
                          and a.query like '%knowledge_documents%'
                        """, Integer.class)).isPositive());
            } finally { release.countDown(); }
            archive.get(5, TimeUnit.SECONDS);
            assertThat(read.get(5, TimeUnit.SECONDS)).isEqualTo(404);
        }
        assertThat(views(id)).isZero();
        assertThat(service.getDocument(admin, id).status().name()).isEqualTo("ARCHIVED");
    }
}
