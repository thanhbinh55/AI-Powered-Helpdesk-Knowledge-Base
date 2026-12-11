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
import org.springframework.http.MediaType;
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
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.*;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Exercises authenticated votes, PostgreSQL upsert/rollback and lifecycle races through HTTP. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeFeedbackPostgresTest {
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
    @SpyBean KnowledgeFeedbackRepository feedback;
    @MockBean EmbeddingProvider embedding;
    private ActorPrincipal admin, agent, customer, otherCustomer;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) { registry.add("app.storage.knowledge-dir", STORAGE::toString); }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-feedback-test-"); }
        catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void setup() {
        admin = account(UserRole.ADMIN);
        agent = account(UserRole.AGENT);
        customer = account(UserRole.CUSTOMER);
        otherCustomer = account(UserRole.CUSTOMER);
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

    private UUID document(boolean web) {
        if (web) return service.createArticle(admin, new KnowledgeArticleRequest("TV article", "# TV\nPower instructions", "TV", List.of("TV"))).id();
        return service.uploadDocument(admin, "Internal policy", new MockMultipartFile("file", "policy.md", "text/markdown",
                "# Internal policy".getBytes(StandardCharsets.UTF_8))).id();
    }

    private UUID publishedArticle() {
        UUID id = document(true);
        worker.pollAndProcessNextJob();
        service.publish(admin, id);
        clearInvocations(embedding);
        return id;
    }

    private ResultActions vote(UUID id, ActorPrincipal actor, boolean helpful) throws Exception {
        return mvc.perform(post("/api/v1/knowledge/documents/{id}/feedback", id).header("Authorization", token(actor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":" + helpful + "}"));
    }

    private JsonNode data(ResultActions result) throws Exception {
        JsonNode value = json.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray()).get("data");
        assertThat(value).isNotNull();
        var fields = new HashSet<String>();
        value.fieldNames().forEachRemaining(fields::add);
        assertThat(fields).containsExactlyInAnyOrder("helpfulCount", "notHelpfulCount", "myVote");
        return value;
    }

    private String snapshot(UUID id) { return db.queryForObject("select to_jsonb(d)::text from knowledge_documents d where id=?", String.class, id); }
    private List<Map<String, Object>> votes(UUID id) {
        return db.queryForList("select * from knowledge_document_feedback where document_id=? order by user_id", id);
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
    void repeatedAndChangedChoicesAlwaysKeepOneVoteAndLeaveDocumentMetricsAlone() throws Exception {
        UUID id = publishedArticle();
        String document = snapshot(id);
        for (boolean choice : List.of(true, true, true, false, false, true)) {
            var response = data(vote(id, customer, choice));
            assertThat(response.get("helpfulCount").asLong()).isEqualTo(choice ? 1 : 0);
            assertThat(response.get("notHelpfulCount").asLong()).isEqualTo(choice ? 0 : 1);
            assertThat(response.get("myVote").asBoolean()).isEqualTo(choice);
            assertThat(votes(id)).singleElement().satisfies(row -> {
                assertThat(row.get("user_id")).isEqualTo(customer.userId());
                assertThat(row.get("helpful")).isEqualTo(choice);
            });
        }
        db.update("update knowledge_document_feedback set updated_at='2000-01-01T00:00:00Z' where document_id=?", id);
        data(vote(id, customer, true));
        assertThat(db.queryForObject("select updated_at > '2000-01-01T00:00:00Z' from knowledge_document_feedback where document_id=?", Boolean.class, id)).isTrue();
        assertThat(snapshot(id)).isEqualTo(document);
        verifyNoInteractions(embedding);
    }

    @Test
    void removingTheVoteReturnsNeutralAndPreservesOtherReadersChoices() throws Exception {
        UUID id = publishedArticle();
        data(vote(id, customer, true));
        data(vote(id, otherCustomer, false));
        for (int attempt = 0; attempt < 2; attempt++) {
            var result = data(mvc.perform(delete("/api/v1/knowledge/documents/{id}/feedback", id)
                    .header("Authorization", token(customer))));
            assertThat(result.get("myVote").isNull()).isTrue();
            assertThat(result.get("helpfulCount").asLong()).isZero();
            assertThat(result.get("notHelpfulCount").asLong()).isEqualTo(1);
        }
        assertThat(votes(id)).singleElement()
                .satisfies(row -> assertThat(row.get("user_id")).isEqualTo(otherCustomer.userId()));
        service.archive(admin, id);
        mvc.perform(delete("/api/v1/knowledge/documents/{id}/feedback", id)
                .header("Authorization", token(otherCustomer))).andExpect(status().isNotFound());
        assertThat(votes(id)).hasSize(1);
    }

    @Test
    void sourceOriginComesFromTheCitedArticleVersionEvenAfterReplacement() {
        String originalUrl = "https://example.com/first";
        UUID id = service.createArticle(admin, new KnowledgeArticleRequest("TV policy",
                "# Power instructions\nFirst check the cable.\n\n## References\n**Nguồn** — [Publisher](" + originalUrl + ")",
                "TV", List.of())).id();
        worker.pollAndProcessNextJob();
        service.publish(admin, id);
        UUID firstChunk = db.queryForObject("select id from knowledge_chunks where document_id=? and chunk_index=0", UUID.class, id);
        assertThat(service.findCitationOrigin(firstChunk)).contains(originalUrl);

        service.updateArticle(admin, id, new KnowledgeArticleRequest("Revised policy",
                "# New policy\n**Nguồn** — [Other publisher](https://example.com/new)", "TV", List.of()));
        worker.pollAndProcessNextJob();
        service.publish(admin, id);
        service.archive(admin, id);
        assertThat(service.findCitationOrigin(firstChunk)).contains(originalUrl);
    }

    @Test
    void votesBelongToTheJwtActorAndRemainIndependentAcrossUsersAndDocuments() throws Exception {
        UUID id = publishedArticle();
        UUID other = publishedArticle();
        String before = snapshot(id);
        data(mvc.perform(post("/api/v1/knowledge/documents/{id}/feedback", id).header("Authorization", token(customer))
                .header("X-User-Id", otherCustomer.userId()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"helpful\":true,\"userId\":\"" + otherCustomer.userId() + "\"}")));
        assertThat(votes(id)).singleElement().satisfies(row -> assertThat(row.get("user_id")).isEqualTo(customer.userId()));
        data(vote(id, otherCustomer, false));
        data(vote(id, agent, true));
        var response = data(vote(id, admin, false));
        assertThat(response.get("helpfulCount").asLong()).isEqualTo(2);
        assertThat(response.get("notHelpfulCount").asLong()).isEqualTo(2);
        assertThat(response.get("myVote").asBoolean()).isFalse();
        assertThat(votes(id)).hasSize(4);
        var independent = data(vote(other, customer, false));
        assertThat(independent.get("helpfulCount").asLong()).isZero();
        assertThat(independent.get("notHelpfulCount").asLong()).isEqualTo(1);
        assertThat(snapshot(id)).isEqualTo(before);
        mvc.perform(get("/api/v1/knowledge/documents/{id}", id).header("Authorization", token(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.helpfulCount").value(2))
                .andExpect(jsonPath("$.data.notHelpfulCount").value(2)).andExpect(jsonPath("$.data.myVote").value(true));
    }

    @Test
    void rejectsMissingNullAndNonBooleanChoicesWithoutWritingAnything() throws Exception {
        UUID id = publishedArticle();
        String document = snapshot(id);
        for (String body : List.of("{}", "{\"helpful\":null}", "null", "[]", "true", "{",
                "{\"helpful\":\"true\"}", "{\"helpful\":\"false\"}", "{\"helpful\":1}", "{\"helpful\":0}",
                "{\"helpful\":[]}", "{\"helpful\":{}}")) {
            mvc.perform(post("/api/v1/knowledge/documents/{id}/feedback", id).header("Authorization", token(customer))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").exists());
        }
        mvc.perform(post("/api/v1/knowledge/documents/{id}/feedback", id).header("Authorization", token(customer))
                .contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/knowledge/documents/{id}/feedback", id).header("Authorization", token(customer))
                .contentType(MediaType.TEXT_PLAIN).content("{\"helpful\":true}")).andExpect(status().isUnsupportedMediaType());
        assertThat(votes(id)).isEmpty();
        assertThat(snapshot(id)).isEqualTo(document);
    }

    @Test
    void rejectsUnauthenticatedDisabledAndMissingResourcesWithoutChangingExistingVotes() throws Exception {
        UUID id = publishedArticle();
        data(vote(id, customer, true));
        var existing = votes(id);
        String document = snapshot(id);
        mvc.perform(post("/api/v1/knowledge/documents/{id}/feedback", id).contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":false}"))
                .andExpect(status().isUnauthorized());
        String disabledToken = token(customer);
        db.update("update users set enabled=false where id=?", customer.userId());
        mvc.perform(post("/api/v1/knowledge/documents/{id}/feedback", id).header("Authorization", disabledToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":false}")).andExpect(status().isForbidden());
        vote(UUID.randomUUID(), otherCustomer, true).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/knowledge/documents/not-a-uuid/feedback").header("Authorization", token(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":true}")).andExpect(status().isBadRequest());
        assertThat(votes(id)).isEqualTo(existing);
        assertThat(snapshot(id)).isEqualTo(document);
    }

    @Test
    void onlyReadyPublishedDocumentsAcceptVotesAndCustomerUploadsStayPrivate() throws Exception {
        for (boolean web : List.of(true, false)) {
            for (String state : List.of("UPLOADED", "PROCESSING", "FAILED", "READY", "READY_PUBLIC", "ARCHIVED")) {
                UUID id = document(web);
                db.update("update knowledge_documents set status=?,published=?,archived_at=case when ? then now() else null end where id=?",
                        state.equals("READY_PUBLIC") ? "READY" : state,
                        List.of("PROCESSING", "FAILED", "READY_PUBLIC").contains(state), state.equals("ARCHIVED"), id);
                db.update("insert into knowledge_document_feedback(document_id,user_id,helpful,updated_at) values(?,?,true,now())", id, agent.userId());
                String before = snapshot(id);
                for (var actor : List.of(customer, admin, agent)) {
                    var previous = votes(id);
                    boolean allowed = state.equals("READY_PUBLIC") && (web || !actor.isCustomer());
                    var response = vote(id, actor, false);
                    if (allowed) assertThat(data(response).get("myVote").asBoolean()).isFalse();
                    else {
                        response.andExpect(status().isNotFound());
                        assertThat(votes(id)).isEqualTo(previous);
                    }
                    assertThat(snapshot(id)).isEqualTo(before);
                }
            }
        }
        verifyNoInteractions(embedding);
    }

    private record Choice(ActorPrincipal actor, boolean helpful) {}

    /** Releases six concurrent callers together and validates each serialized upsert response. */
    private List<JsonNode> concurrentVotes(UUID id, List<Choice> choices) throws Exception {
        var ready = new CountDownLatch(6);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(6)) {
            var pending = new ArrayList<Future<JsonNode>>();
            for (var choice : choices) pending.add(executor.submit(() -> {
                ready.countDown();
                assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                var result = data(vote(id, choice.actor(), choice.helpful()));
                assertThat(result.get("myVote").asBoolean()).isEqualTo(choice.helpful());
                return result;
            }));
            try { assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue(); }
            finally { start.countDown(); }
            var results = new ArrayList<JsonNode>();
            for (var request : pending) results.add(request.get(15, TimeUnit.SECONDS));
            return results;
        }
    }

    @Test
    void concurrentChangesByTheSameUserNeverCreateMoreThanOneVote() throws Exception {
        UUID id = publishedArticle();
        String before = snapshot(id);
        var choices = new ArrayList<Choice>();
        for (int index = 0; index < 12; index++) choices.add(new Choice(customer, index % 2 == 0));
        for (var result : concurrentVotes(id, choices)) {
            assertThat(result.get("helpfulCount").asLong() + result.get("notHelpfulCount").asLong()).isEqualTo(1);
        }
        assertThat(votes(id)).hasSize(1);
        assertThat(data(vote(id, customer, true)).get("helpfulCount").asLong()).isEqualTo(1);
        assertThat(snapshot(id)).isEqualTo(before);
    }

    @Test
    void concurrentVotesByDifferentUsersReturnValidTotalsAndOneRowPerUser() throws Exception {
        UUID id = publishedArticle();
        var choices = new ArrayList<Choice>();
        for (int repeat = 0; repeat < 4; repeat++) {
            choices.add(new Choice(customer, true));
            choices.add(new Choice(otherCustomer, false));
            choices.add(new Choice(agent, true));
            choices.add(new Choice(admin, false));
        }
        for (var result : concurrentVotes(id, choices)) {
            assertThat(result.get("helpfulCount").asLong() + result.get("notHelpfulCount").asLong()).isBetween(1L, 4L);
        }
        assertThat(votes(id)).hasSize(4).filteredOn(row -> row.get("helpful").equals(true)).hasSize(2);
        var response = data(vote(id, customer, true));
        assertThat(response.get("helpfulCount").asLong()).isEqualTo(2);
        assertThat(response.get("notHelpfulCount").asLong()).isEqualTo(2);
        assertThat(db.queryForObject("select view_count from knowledge_documents where id=?", Long.class, id)).isZero();
    }

    @Test
    void aFailureAfterUpsertRollsBackBothNewVotesAndChangesToExistingVotes() throws Exception {
        UUID id = publishedArticle();
        String before = snapshot(id);
        doAnswer(call -> {
            assertThat(votes(id)).singleElement().satisfies(row -> assertThat(row.get("helpful")).isEqualTo(false));
            throw new IllegalStateException("Fixture aggregation failure after SQL upsert");
        }).when(feedback).readVotes(eq(id), any(UUID.class));
        vote(id, customer, false).andExpect(status().isInternalServerError());
        assertThat(votes(id)).isEmpty();
        db.update("insert into knowledge_document_feedback(document_id,user_id,helpful,updated_at) values(?,?,true,'2000-01-01T00:00:00Z')", id, customer.userId());
        var original = votes(id);
        vote(id, customer, false).andExpect(status().isInternalServerError());
        assertThat(votes(id)).isEqualTo(original);
        assertThat(snapshot(id)).isEqualTo(before);
    }

    private void awaitDocumentWaiter() {
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(db.queryForObject("""
                select count(*) from pg_locks l join pg_stat_activity a on a.pid=l.pid
                where not l.granted and l.locktype='transactionid' and a.datname=current_database()
                  and a.query like '%knowledge_documents%'
                """, Integer.class)).isPositive());
    }

    @Test
    void aVoteWaitingForArchiveOrEditRechecksVisibilityAndPreservesThePreviousChoice() throws Exception {
        for (String action : List.of("archive", "edit")) {
            UUID id = publishedArticle();
            data(vote(id, customer, true));
            var previous = votes(id);
            String auth = token(customer);
            var changed = new CountDownLatch(1);
            var release = new CountDownLatch(1);
            try (var executor = Executors.newFixedThreadPool(2)) {
                var lifecycle = executor.submit(() -> new TransactionTemplate(manager).executeWithoutResult(transaction -> {
                    if (action.equals("archive")) service.archive(admin, id);
                    else service.updateArticle(admin, id, new KnowledgeArticleRequest("Revised", "# New source", "TV", List.of()));
                    documents.flush();
                    changed.countDown();
                    try { assertThat(release.await(10, TimeUnit.SECONDS)).isTrue(); }
                    catch (InterruptedException exception) { throw new IllegalStateException(exception); }
                }));
                Future<Integer> response;
                try {
                    assertThat(changed.await(5, TimeUnit.SECONDS)).isTrue();
                    response = executor.submit(() -> mvc.perform(post("/api/v1/knowledge/documents/{id}/feedback", id)
                            .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content("{\"helpful\":false}"))
                            .andReturn().getResponse().getStatus());
                    awaitDocumentWaiter();
                } finally { release.countDown(); }
                lifecycle.get(5, TimeUnit.SECONDS);
                assertThat(response.get(5, TimeUnit.SECONDS)).isEqualTo(404);
            }
            assertThat(votes(id)).isEqualTo(previous);
            assertThat(db.queryForObject("select view_count from knowledge_documents where id=?", Long.class, id)).isZero();
        }
    }

    @Test
    void aVoteAlreadyHoldingTheDocumentLockCommitsBeforeArchiveAndIsRetained() throws Exception {
        UUID id = publishedArticle();
        var inserted = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        doAnswer(call -> {
            call.callRealMethod();
            inserted.countDown();
            assertThat(release.await(10, TimeUnit.SECONDS)).isTrue();
            return null;
        }).when(feedback).upsert(eq(id), eq(customer.userId()), eq(true));
        try (var executor = Executors.newFixedThreadPool(2)) {
            var response = executor.submit(() -> data(vote(id, customer, true)));
            Future<?> archive;
            try {
                assertThat(inserted.await(5, TimeUnit.SECONDS)).isTrue();
                archive = executor.submit(() -> service.archive(admin, id));
                awaitDocumentWaiter();
            } finally { release.countDown(); }
            assertThat(response.get(5, TimeUnit.SECONDS).get("myVote").asBoolean()).isTrue();
            archive.get(5, TimeUnit.SECONDS);
        }
        assertThat(service.getDocument(admin, id).status().name()).isEqualTo("ARCHIVED");
        assertThat(votes(id)).singleElement().satisfies(row -> assertThat(row.get("helpful")).isEqualTo(true));
        vote(id, customer, false).andExpect(status().isNotFound());
    }
}
