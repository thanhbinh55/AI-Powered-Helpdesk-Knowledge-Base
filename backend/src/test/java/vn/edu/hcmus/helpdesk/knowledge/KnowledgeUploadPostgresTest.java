package vn.edu.hcmus.helpdesk.knowledge;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeChunkRepository;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifies upload transactions, JWT access and pgvector mappings against the Flyway schema. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeUploadPostgresTest {
    private static final Path STORAGE = createStorage();
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    @Autowired JwtTokenProvider tokens;
    @Autowired UserRepository users;
    @Autowired KnowledgeApplicationService service;
    @Autowired KnowledgeChunkRepository chunks;
    private final List<UUID> userIds = new ArrayList<>();
    private UUID adminId;
    private String admin, agent, customer;

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("app.storage.knowledge-dir", STORAGE::toString);
    }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-upload-test-"); }
        catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void accounts() {
        admin = account(UserRole.ADMIN);
        adminId = userIds.getFirst();
        agent = account(UserRole.AGENT);
        customer = account(UserRole.CUSTOMER);
    }

    private String account(UserRole role) {
        UUID id = UUID.randomUUID();
        userIds.add(id);
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,?,?,?)",
                id, id + "@example.test", "fixture", role.name(), role.name());
        return "Bearer " + tokens.generateAccessToken(users.findById(id).orElseThrow(), Instant.now());
    }

    @AfterEach
    void cleanup() throws Exception {
        db.update("delete from knowledge_chunks where document_id in (select id from knowledge_documents where uploaded_by=?)", adminId);
        db.update("delete from knowledge_ingestion_jobs where document_id in (select id from knowledge_documents where uploaded_by=?)", adminId);
        db.update("delete from knowledge_documents where uploaded_by=?", adminId);
        for (UUID id : userIds) db.update("delete from users where id=?", id);
        try (var files = Files.list(STORAGE)) {
            for (Path path : files.toList()) Files.delete(path);
        }
    }

    private MockMultipartFile file() {
        return new MockMultipartFile("file", "policy.md", "application/octet-stream", "# Policy\nTV warranty".getBytes());
    }

    private UUID upload() throws Exception {
        String body = mvc.perform(multipart("/api/v1/knowledge/documents").file(file())
                        .param("title", "TV policy").header("Authorization", admin))
                .andExpect(status().isAccepted()).andExpect(jsonPath("$.data.status").value("UPLOADED"))
                .andExpect(jsonPath("$.data.published").value(false))
                .andExpect(jsonPath("$.data.storageKey").doesNotExist()).andReturn().getResponse().getContentAsString();
        return UUID.fromString(json.readTree(body).path("data").path("id").asText());
    }

    @Test
    void uploadPersistsPrivateSourceAndOnePendingJob() throws Exception {
        UUID id = upload();
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs where document_id=? and status='PENDING' and attempts=0 and max_attempts=3", Integer.class, id)).isEqualTo(1);
        String key = db.queryForObject("select storage_key from knowledge_documents where id=?", String.class, id);
        assertThat(Files.readAllBytes(STORAGE.resolve(key))).containsExactly(file().getBytes());
        assertThat(db.queryForObject("select content_hash from knowledge_documents where id=?", String.class, id)).hasSize(64);
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page.size").value(20));
    }

    @Test
    void sanitizedFilenamesUseDistinctServerKeysAndPreserveSourceBytes() throws Exception {
        byte[] content = "# Policy\nTV warranty".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var keys = new HashSet<String>();
        for (String filename : List.of("../../po\r\nlicy.md", "C:\\fakepath\\policy.md", "po\u0085li\u009fcy.md")) {
            var file = new MockMultipartFile("file", filename, "application/x-msdownload", content);
            var response = mvc.perform(multipart("/api/v1/knowledge/documents").file(file).param("title", "TV warranty")
                            .header("Authorization", admin))
                    .andExpect(status().isAccepted()).andExpect(jsonPath("$.data.originalFilename").value("policy.md"))
                    .andExpect(jsonPath("$.data.mimeType").value("text/markdown"))
                    .andExpect(jsonPath("$.data.storageKey").doesNotExist()).andReturn().getResponse().getContentAsString();
            UUID id = UUID.fromString(json.readTree(response).at("/data/id").asText());
            String key = db.queryForObject("select storage_key from knowledge_documents where id=?", String.class, id);
            assertThat(key).isEqualTo(UUID.fromString(key).toString());
            assertThat(keys.add(key)).isTrue();
            assertThat(Files.readAllBytes(STORAGE.resolve(key))).containsExactly(content);
            assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs where document_id=? and status='PENDING' and attempts=0", Integer.class, id)).isEqualTo(1);
        }
        try (var files = Files.list(STORAGE)) {
            assertThat(files.map(path -> path.getFileName().toString()).toList()).containsExactlyInAnyOrderElementsOf(keys);
        }
    }

    @Test
    void deniesForgedHeadersCustomerAndAgentUploads() throws Exception {
        long initialJobs = db.queryForObject("select count(*) from knowledge_ingestion_jobs", Long.class);
        mvc.perform(multipart("/api/v1/knowledge/documents").file(file()).param("title", "Denied")
                        .header("X-Actor-Id", adminId).header("X-Actor-Role", "ADMIN"))
                .andExpect(status().isUnauthorized());
        for (String token : List.of(agent, customer)) {
            mvc.perform(multipart("/api/v1/knowledge/documents").file(file()).param("title", "Denied")
                            .header("Authorization", token)).andExpect(status().isForbidden());
        }
        db.update("update users set enabled=false where id=?", adminId);
        mvc.perform(get("/api/v1/knowledge/documents").header("Authorization", admin)).andExpect(status().isForbidden());
        assertThat(db.queryForObject("select count(*) from knowledge_documents where uploaded_by=?", Integer.class, adminId)).isZero();
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs", Long.class)).isEqualTo(initialJobs);
        try (var files = Files.list(STORAGE)) { assertThat(files.count()).isZero(); }
    }

    @Test
    void agentVisibilityRechecksPublicationAndVectorMapping() throws Exception {
        UUID id = upload();
        String url = "/api/v1/knowledge/documents/" + id;
        mvc.perform(get(url).header("Authorization", agent)).andExpect(status().isNotFound());
        db.update("update knowledge_documents set status='READY',published=true where id=?", id);
        mvc.perform(get(url).header("Authorization", agent)).andExpect(status().isOk());
        UUID chunk = UUID.randomUUID();
        db.update("insert into knowledge_chunks(id,document_id,chunk_index,content,embedding) values(?,?,0,'Policy',cast(? as vector))",
                chunk, id, "[1" + ",0".repeat(767) + "]");
        assertThat(chunks.findById(chunk).orElseThrow().getEmbedding()).hasSize(768);
        db.update("update knowledge_documents set status='ARCHIVED',published=false,archived_at=now() where id=?", id);
        mvc.perform(get(url).header("Authorization", agent)).andExpect(status().isNotFound());
        mvc.perform(get(url).header("Authorization", admin)).andExpect(status().isOk());
    }

    @Test
    void foreignKeyFailureRollsBackDocumentAndRemovesSource() throws Exception {
        var nonexistent = new ActorPrincipal(UUID.randomUUID(), "absent@example.test", UserRole.ADMIN, true);
        assertThatThrownBy(() -> service.uploadDocument(nonexistent, "Rollback", file())).isInstanceOf(RuntimeException.class);
        try (var files = Files.list(STORAGE)) { assertThat(files.count()).isZero(); }
        assertThat(db.queryForObject("select count(*) from knowledge_documents where uploaded_by=?", Integer.class, nonexistent.userId())).isZero();
    }
}
