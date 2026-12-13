package vn.edu.hcmus.helpdesk.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeArticleRequest;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionWorker;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifies weighted ranking with controlled vectors, public visibility and the exact read contract. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgePublicSearchPostgresTest {
    private static final Path STORAGE = createStorage();
    private static final String URL = "/api/v1/knowledge/public-search";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired JwtTokenProvider tokens;
    @Autowired UserRepository users;
    @Autowired KnowledgeApplicationService service;
    @Autowired KnowledgeIngestionWorker worker;
    @MockBean EmbeddingProvider embedding;
    private ActorPrincipal admin, agent, customer, otherCustomer;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) { registry.add("app.storage.knowledge-dir", STORAGE::toString); }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-public-search-test-"); }
        catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void setup() {
        service.resetPublicSearchState();
        admin = account(UserRole.ADMIN);
        agent = account(UserRole.AGENT);
        customer = account(UserRole.CUSTOMER);
        otherCustomer = account(UserRole.CUSTOMER);
        when(embedding.embed(anyString())).thenAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new EmbeddingResult("test-768", 768, vector(1));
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

    /** Isolates the ranking fixtures from existing upload vectors in the test database. */
    private static float[] vector(float cosine) {
        float[] result = new float[768];
        result[700] = cosine;
        result[701] = (float) Math.sqrt(Math.max(0, 1 - cosine * cosine));
        return result;
    }

    private void setVector(UUID id, int version, float cosine) {
        db.update("update knowledge_chunks set embedding=cast(? as vector) where document_id=? and document_version=?", Arrays.toString(vector(cosine)), id, version);
    }

    private UUID article(String title, String content, float cosine) {
        UUID id = service.createArticle(admin, new KnowledgeArticleRequest(title, content, "TV", List.of("TV", "Bảo hành"))).id();
        worker.pollAndProcessNextJob();
        service.publish(admin, id);
        setVector(id, 1, cosine);
        return id;
    }

    private UUID upload() {
        UUID id = service.uploadDocument(admin, "Internal warranty", new MockMultipartFile("file", "internal.md", "text/markdown",
                "warranty ".repeat(100).getBytes(StandardCharsets.UTF_8))).id();
        worker.pollAndProcessNextJob();
        service.publish(admin, id);
        setVector(id, 1, 1);
        return id;
    }

    private ResultActions search(ActorPrincipal actor, String query, int limit) throws Exception {
        var request = get(URL).header("Authorization", token(actor)).param("limit", Integer.toString(limit));
        if (query != null) request.param("q", query);
        return mvc.perform(request);
    }

    private JsonNode data(ResultActions result) throws Exception {
        var rows = json.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray()).get("data");
        assertThat(rows.isArray()).isTrue();
        for (var row : rows) {
            var fields = new HashSet<String>();
            row.fieldNames().forEachRemaining(fields::add);
            assertThat(fields).containsExactlyInAnyOrder("documentId", "title", "excerpt", "category", "tags", "viewCount", "updatedAt",
                    "helpfulCount", "notHelpfulCount", "myVote");
        }
        return rows;
    }

    private List<UUID> ids(JsonNode rows) {
        var result = new ArrayList<UUID>();
        for (var row : rows) result.add(UUID.fromString(row.get("documentId").asText()));
        return result;
    }

    private String snapshot(UUID id) { return db.queryForObject("select to_jsonb(d)::text from knowledge_documents d where id=?", String.class, id); }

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
    void missingOrBlankQueryListsNewestPublicArticlesWithoutEmbeddingOrCountingViews() throws Exception {
        UUID a = article("First tied", "# First source", -1);
        UUID b = article("Second tied", "# Second source", -1);
        UUID older = article("Older", "# Older source", -1);
        UUID internal = upload();
        UUID draft = article("Unpublished", "# Draft source", 1);
        db.update("update knowledge_documents set updated_at='2030-01-01T00:00:00Z' where id in (?,?)", a, b);
        db.update("update knowledge_documents set updated_at='2020-01-01T00:00:00Z' where id=?", older);
        db.update("update knowledge_documents set updated_at='2040-01-01T00:00:00Z' where id=?", internal);
        db.update("update knowledge_documents set published=false,updated_at='2040-01-01T00:00:00Z' where id=?", draft);
        var expected = db.queryForList("select id from knowledge_documents where id in (?,?) order by id", UUID.class, a, b);
        var before = Map.of(a, snapshot(a), b, snapshot(b), older, snapshot(older));
        clearInvocations(embedding);
        for (var actor : List.of(customer, agent, admin)) {
            for (String query : Arrays.asList(null, "", " \t ")) assertThat(ids(data(search(actor, query, 2)))).isEqualTo(expected);
        }
        mvc.perform(get(URL).header("Authorization", token(customer))).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(3));
        for (var entry : before.entrySet()) assertThat(snapshot(entry.getKey())).isEqualTo(entry.getValue());
        for (UUID id : List.of(a, b, older)) service.archive(admin, id);
        assertThat(data(search(customer, "", 20))).isEmpty();
        verifyNoInteractions(embedding);
    }

    @Test
    void combinesSeventyPercentVectorAndThirtyPercentKeywordInsteadOfUsingEitherAlone() throws Exception {
        UUID vectorOnly = article("Vector only", "Power instructions", 1);
        UUID balanced = article("Balanced", "warranty ".repeat(40), 0.8f);
        UUID keywordBoost = article("Keyword boost", "warranty ".repeat(40), 0.72f);
        UUID belowVectorOnly = article("Below vector only", "warranty ".repeat(7), 0.8f);
        UUID keywordOnly = article("Keyword only", "warranty ".repeat(100), 0);
        UUID lowVector = article("Low vector", "Quiet instructions", 0.2f);
        UUID negativeButKeyword = article("Negative vector with keyword", "warranty", -1);
        article("Zero hybrid score", "Unrelated source", -1);
        double keyword = db.queryForObject("select ts_rank_cd(to_tsvector('simple'::regconfig,repeat('warranty ',40)),websearch_to_tsquery('simple'::regconfig,'warranty'),32)", Double.class);
        assertThat(keyword).isCloseTo(0.8, within(0.000001));
        // 0.5/0.5 would move Below above Vector; 0.8/0.2 would move Keyword boost below Vector.
        // Low vector (0.2 < 0.55) with no keyword match is excluded by the relevance threshold.
        clearInvocations(embedding);
        var rows = data(search(customer, " warranty ", 20));
        assertThat(ids(rows)).containsExactly(balanced, keywordBoost, vectorOnly, belowVectorOnly, keywordOnly, negativeButKeyword);
        assertThat(ids(rows)).doesNotContain(lowVector);
        verify(embedding, times(1)).embed("warranty");
    }

    @Test
    void excludesUploadsAndEveryHiddenStateBeforeTopKWhileStaffRetrievalStillFindsUploads() throws Exception {
        UUID visible = article("Visible", "Public power guide", 0.6f);
        UUID internal = upload();
        for (String state : List.of("UPLOADED", "PROCESSING", "FAILED", "READY", "ARCHIVED")) {
            UUID hidden = article("Hidden " + state, "warranty ".repeat(100), 1);
            db.update("update knowledge_documents set status=?,published=?,archived_at=case when ? then now() else null end where id=?",
                    state, List.of("UPLOADED", "PROCESSING", "FAILED").contains(state), state.equals("ARCHIVED"), hidden);
        }
        clearInvocations(embedding);
        for (var actor : List.of(customer, agent, admin)) assertThat(ids(data(search(actor, "warranty", 1)))).containsExactly(visible);
        assertThat(service.search("warranty", agent, 1, 0.72)).singleElement().satisfies(chunk -> assertThat(chunk.documentId()).isEqualTo(internal));
        mvc.perform(get("/api/v1/knowledge/search").header("Authorization", token(customer)).param("q", "warranty")).andExpect(status().isForbidden());
    }

    @Test
    void choosesTheBestChunkPerDocumentBeforeLimitingAndReturnsExactMetadataAndActorVotes() throws Exception {
        UUID multi = article("TV details", "# First\nFirst source\n## Best\n" + "📺".repeat(600), 1);
        UUID other = article("Another article", "Another source", 0.95f);
        db.update("update knowledge_chunks set embedding=cast(? as vector) where document_id=? and chunk_index=0", Arrays.toString(vector(0.99f)), multi);
        db.update("update knowledge_documents set view_count=41,updated_at='2026-12-01T00:00:00Z' where id=?", multi);
        for (var vote : Map.of(customer.userId(), true, otherCustomer.userId(), false, agent.userId(), true).entrySet()) {
            db.update("insert into knowledge_document_feedback(document_id,user_id,helpful,updated_at) values(?,?,?,now())", multi, vote.getKey(), vote.getValue());
        }
        String before = snapshot(multi);
        clearInvocations(embedding);
        for (var actor : List.of(customer, otherCustomer, admin)) {
            var rows = data(search(actor, "unmatched", 2));
            assertThat(ids(rows)).containsExactly(multi, other);
            var row = rows.get(0);
            assertThat(row.get("title").asText()).isEqualTo("TV details");
            assertThat(row.get("category").asText()).isEqualTo("TV");
            assertThat(row.get("tags").toString()).isEqualTo("[\"TV\",\"Bảo hành\"]");
            assertThat(row.get("viewCount").asLong()).isEqualTo(41);
            assertThat(Instant.parse(row.get("updatedAt").asText())).isEqualTo(Instant.parse("2026-12-01T00:00:00Z"));
            assertThat(row.get("helpfulCount").asLong()).isEqualTo(2);
            assertThat(row.get("notHelpfulCount").asLong()).isEqualTo(1);
            if (actor.isAdmin()) assertThat(row.get("myVote").isNull()).isTrue();
            else assertThat(row.get("myVote").asBoolean()).isEqualTo(actor.equals(customer));
            String excerpt = row.get("excerpt").asText();
            assertThat(excerpt).startsWith("## Best\n").endsWith("📺");
            assertThat(excerpt.codePointCount(0, excerpt.length())).isEqualTo(500);
        }
        assertThat(snapshot(multi)).isEqualTo(before);
        var newest = data(search(customer, "", 20));
        assertThat(newest).hasSize(2);
        for (var row : newest) if (row.get("documentId").asText().equals(multi.toString())) {
            assertThat(row.get("excerpt").asText()).isEqualTo("# First\nFirst source");
            assertThat(row.get("helpfulCount").asLong()).isEqualTo(2);
            assertThat(row.get("myVote").asBoolean()).isTrue();
        }
    }

    @Test
    void searchAndNewestUseOnlyCurrentChunksAndRetainOldRowsAfterRevisionAndArchive() throws Exception {
        UUID id = article("Original", "warranty old source", 1);
        String old = db.queryForObject("select to_jsonb(c)::text from knowledge_chunks c where document_id=?", String.class, id);
        service.updateArticle(admin, id, new KnowledgeArticleRequest("Revised", "# Current\nNew instructions", "TV", List.of("New")));
        worker.pollAndProcessNextJob();
        clearInvocations(embedding);
        assertThat(data(search(customer, "", 20))).isEmpty();
        assertThat(data(search(customer, "warranty", 20))).isEmpty();
        service.publish(admin, id);
        setVector(id, 2, -1);
        assertThat(data(search(customer, "warranty", 20))).isEmpty();
        var newest = data(search(customer, null, 20));
        assertThat(ids(newest)).containsExactly(id);
        assertThat(newest.get(0).get("excerpt").asText()).isEqualTo("# Current\nNew instructions");
        setVector(id, 2, 0.6f);
        var current = data(search(customer, "warranty", 20));
        assertThat(ids(current)).containsExactly(id);
        assertThat(current.get(0).get("title").asText()).isEqualTo("Revised");
        assertThat(current.get(0).get("excerpt").asText()).contains("New instructions");
        service.archive(admin, id);
        assertThat(data(search(customer, "warranty", 20))).isEmpty();
        assertThat(data(search(customer, null, 20))).isEmpty();
        assertThat(db.queryForObject("select to_jsonb(c)::text from knowledge_chunks c where document_id=? and document_version=1", String.class, id)).isEqualTo(old);
        assertThat(db.queryForObject("select count(*) from knowledge_chunks where document_id=?", Integer.class, id)).isEqualTo(2);
    }

    @Test
    void simpleKeywordSearchPreservesVietnameseAccentsAndHandlesWebsearchSyntaxAsData() throws Exception {
        UUID accented = article("Có dấu", "Bảo hành TV chính hãng", 0);
        UUID ascii = service.createArticle(admin, new KnowledgeArticleRequest("Khong dau", "Bao hanh TV chinh hang", "TV", List.of("TV", "Bao hanh"))).id();
        worker.pollAndProcessNextJob();
        service.publish(admin, ascii);
        setVector(ascii, 1, 0);
        clearInvocations(embedding);
        assertThat(ids(data(search(customer, "\"bảo hành\"", 20)))).containsExactly(accented);
        assertThat(ids(data(search(customer, "\"bao hanh\"", 20)))).containsExactly(ascii);
        assertThat(data(search(customer, "' OR 1=1 --", 20))).isEmpty();
        verify(embedding).embed("' OR 1=1 --");
    }

    @Test
    void validatesAuthenticationQueryAndLimitBeforeCallingTheProvider() throws Exception {
        UUID id = article("Public", "warranty", 1);
        String before = snapshot(id);
        clearInvocations(embedding);
        mvc.perform(get(URL).param("q", "warranty")).andExpect(status().isUnauthorized());
        for (int limit : List.of(-1, 0, 21)) search(customer, "warranty", limit).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        search(customer, "x".repeat(501), 1).andExpect(status().isBadRequest());
        search(customer, "bad\u0000query", 1).andExpect(status().isBadRequest());
        mvc.perform(get(URL).header("Authorization", token(customer)).param("limit", "invalid")).andExpect(status().isBadRequest());
        String disabled = token(customer);
        db.update("update users set enabled=false where id=?", customer.userId());
        mvc.perform(get(URL).header("Authorization", disabled).param("q", "warranty")).andExpect(status().isForbidden());
        assertThat(snapshot(id)).isEqualTo(before);
        verifyNoInteractions(embedding);
    }

    @Test
    void rejectsInvalidProviderVectorsWithoutFallingBackToKeywordSearch() throws Exception {
        article("Keyword match", "warranty ".repeat(100), 1);
        float[] nan = vector(1), infinite = vector(1);
        nan[0] = Float.NaN;
        infinite[0] = Float.POSITIVE_INFINITY;
        for (var invalid : Arrays.asList(null, new EmbeddingResult("test", 767, vector(1)),
                new EmbeddingResult("test", 768, new float[767]), new EmbeddingResult("test", 768, new float[768]),
                new EmbeddingResult("test", 768, null), new EmbeddingResult("", 768, vector(1)),
                new EmbeddingResult("test", 768, nan), new EmbeddingResult("test", 768, infinite))) {
            doReturn(invalid).when(embedding).embed(anyString());
            search(customer, "warranty", 20).andExpect(status().isBadGateway()).andExpect(jsonPath("$.error.code").value("AI_PROVIDER_ERROR"));
        }
    }

    @Test
    void propagatesProviderErrorsWhileBlankQueriesRemainAvailableWithoutTheProvider() throws Exception {
        UUID id = article("Keyword match", "warranty ".repeat(100), 1);
        for (var error : Map.of(ErrorCode.AI_RATE_LIMITED, HttpStatus.TOO_MANY_REQUESTS,
                ErrorCode.AI_PROVIDER_TIMEOUT, HttpStatus.GATEWAY_TIMEOUT, ErrorCode.AI_PROVIDER_ERROR, HttpStatus.BAD_GATEWAY).entrySet()) {
            doThrow(new AppException(error.getKey(), "Provider unavailable", error.getValue())).when(embedding).embed(anyString());
            search(customer, "warranty", 20).andExpect(status().is(error.getValue().value())).andExpect(jsonPath("$.error.code").value(error.getKey().name()));
            assertThat(ids(data(search(customer, "", 20)))).containsExactly(id);
        }
    }

    @Test
    void filtersByCategoryMatchesTitleAndTagsCachesEmbeddingsAndRateLimits() throws Exception {
        UUID tvId = article("Hướng dẫn HDMI", "Nội dung chung", -1);
        UUID fridgeId = service.createArticle(admin, new KnowledgeArticleRequest("Bảo hành tủ lạnh", "Nội dung tủ lạnh", "Tủ lạnh", List.of("LG", "Inverter"))).id();
        worker.pollAndProcessNextJob();
        service.publish(admin, fridgeId);
        setVector(fridgeId, 1, -1);

        var tvNewest = data(mvc.perform(get(URL).header("Authorization", token(customer)).param("category", "tv")));
        assertThat(ids(tvNewest)).containsExactly(tvId);

        var byTitle = data(search(customer, "HDMI", 10));
        assertThat(ids(byTitle)).containsExactly(tvId);

        clearInvocations(embedding);
        var byTag = data(search(customer, "inverter", 10));
        assertThat(ids(byTag)).containsExactly(fridgeId);
        data(search(otherCustomer, "INVERTER", 10));
        verify(embedding, times(1)).embed("inverter");

        for (int i = 0; i < 28; i++) {
            search(customer, "query-" + i, 10).andExpect(status().isOk());
        }
        search(customer, "query-overflow", 10)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("AI_RATE_LIMITED"));
    }

    @Test
    void cursorSearchPagesNewestAndHybridQueriesDeterministicallyAndRejectsInvalidCursors() throws Exception {
        UUID tv1 = article("Hướng dẫn HDMI căn bản", "Kiểm tra dây cáp HDMI trên TV.", 0.95f);
        UUID tv2 = article("Hướng dẫn HDMI nâng cao", "Cấu hình âm thanh HDMI ARC trên TV.", 0.60f);
        UUID fridge = service.createArticle(admin,
                new KnowledgeArticleRequest("Bảo hành tủ lạnh Inverter", "Thông tin tủ lạnh.", "Tủ lạnh", List.of("Tủ lạnh")))
                .id();
        worker.pollAndProcessNextJob();
        service.publish(admin, fridge);
        setVector(fridge, 1, 0.10f);

        String p1Json = mvc.perform(get(URL + "/cursor")
                        .header("Authorization", token(customer))
                        .param("category", "tv")
                        .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.hasNext").value(true))
                .andReturn().getResponse().getContentAsString();
        JsonNode p1 = json.readTree(p1Json);
        assertThat(p1.path("data")).hasSize(1);
        String newestCursor = p1.path("page").path("nextCursor").asText();
        assertThat(newestCursor).isNotBlank();

        String p2Json = mvc.perform(get(URL + "/cursor")
                        .header("Authorization", token(customer))
                        .param("category", "tv")
                        .param("limit", "1")
                        .param("cursor", newestCursor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.hasNext").value(false))
                .andReturn().getResponse().getContentAsString();
        JsonNode p2 = json.readTree(p2Json);
        assertThat(p2.path("data")).hasSize(1);
        Set<UUID> newestIds = Set.of(
                UUID.fromString(p1.path("data").get(0).path("documentId").asText()),
                UUID.fromString(p2.path("data").get(0).path("documentId").asText()));
        assertThat(newestIds).containsExactlyInAnyOrder(tv1, tv2);

        String h1Json = mvc.perform(get(URL + "/cursor")
                        .header("Authorization", token(customer))
                        .param("q", "HDMI")
                        .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.hasNext").value(true))
                .andReturn().getResponse().getContentAsString();
        JsonNode h1 = json.readTree(h1Json);
        String hybridCursor = h1.path("page").path("nextCursor").asText();

        String h2Json = mvc.perform(get(URL + "/cursor")
                        .header("Authorization", token(customer))
                        .param("q", "HDMI")
                        .param("limit", "1")
                        .param("cursor", hybridCursor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.hasNext").value(false))
                .andReturn().getResponse().getContentAsString();
        JsonNode h2 = json.readTree(h2Json);
        assertThat(h1.path("data").get(0).path("documentId").asText()).isEqualTo(tv1.toString());
        assertThat(h2.path("data").get(0).path("documentId").asText()).isEqualTo(tv2.toString());

        mvc.perform(get(URL + "/cursor")
                        .header("Authorization", token(customer))
                        .param("q", "HDMI")
                        .param("cursor", newestCursor))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        mvc.perform(get(URL + "/cursor")
                        .header("Authorization", token(customer))
                        .param("cursor", "broken!cursor"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }
}
