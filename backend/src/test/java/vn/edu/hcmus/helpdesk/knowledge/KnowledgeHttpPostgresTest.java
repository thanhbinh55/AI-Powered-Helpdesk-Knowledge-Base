package vn.edu.hcmus.helpdesk.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.LinkedMultiValueMap;
import vn.edu.hcmus.helpdesk.common.ai.DeterministicMockEmbeddingProvider;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeFileValidator;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionWorker;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import java.io.*;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Exercises the real servlet multipart boundary, JWT filter, private storage and ingestion on PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeHttpPostgresTest {
    private static final Path STORAGE = createStorage();
    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate db;
    @Autowired KnowledgeIngestionWorker worker;
    @Autowired JwtTokenProvider tokens;
    @Autowired UserRepository users;
    @MockBean EmbeddingProvider embedding;
    private UUID adminId, agentId;
    private String adminToken, agentToken;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.storage.knowledge-dir", STORAGE::toString);
    }

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-http-test-"); }
        catch (IOException exception) { throw new IllegalStateException(exception); }
    }

    @BeforeEach
    void setup() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(20));
        http.getRestTemplate().setRequestFactory(factory);
        adminId = account("ADMIN");
        agentId = account("AGENT");
        adminToken = tokens.generateAccessToken(users.findById(adminId).orElseThrow(), Instant.now());
        agentToken = tokens.generateAccessToken(users.findById(agentId).orElseThrow(), Instant.now());
        when(embedding.embed(anyString())).thenAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return new DeterministicMockEmbeddingProvider().embed(call.getArgument(0));
        });
    }

    private UUID account(String role) {
        UUID id = UUID.randomUUID();
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture','HTTP acceptance',?)",
                id, id + "@example.test", role);
        return id;
    }

    @AfterEach
    void cleanup() throws IOException {
        db.update("delete from knowledge_chunks where document_id in(select id from knowledge_documents where uploaded_by=?)", adminId);
        db.update("delete from knowledge_ingestion_jobs where document_id in(select id from knowledge_documents where uploaded_by=?)", adminId);
        db.update("delete from knowledge_documents where uploaded_by=?", adminId);
        db.update("delete from users where id in (?,?)", adminId, agentId);
        try (var files = Files.list(STORAGE)) { for (Path path : files.toList()) Files.delete(path); }
    }

    /** Sends bytes through the embedded HTTP server, including its configured multipart size limits. */
    private ResponseEntity<JsonNode> upload(String filename, byte[] bytes, String token) {
        var body = new LinkedMultiValueMap<String, Object>();
        body.add("title", "HTTP acceptance " + filename);
        var file = new ByteArrayResource(bytes) {
            @Override public String getFilename() { return filename; }
        };
        var partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        body.add("file", new HttpEntity<>(file, partHeaders));
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setBearerAuth(token);
        return http.exchange("/api/v1/knowledge/documents", HttpMethod.POST, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private ResponseEntity<JsonNode> request(String path, HttpMethod method, String token) {
        var headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return http.exchange(path, method, new HttpEntity<>(headers), JsonNode.class);
    }

    private static byte[] textPdf() throws IOException {
        try (var pdf = new PDDocument(); var output = new ByteArrayOutputStream()) {
            pdf.addPage(new PDPage());
            pdf.addPage(new PDPage());
            try (var content = new PDPageContentStream(pdf, pdf.getPage(1))) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(20, 100);
                content.showText("TV warranty and power troubleshooting");
                content.endText();
            }
            pdf.save(output);
            return output.toByteArray();
        }
    }

    @Test
    void pdfTxtAndMarkdownReachReadyThroughHttpAndWorkerWithoutPublishing() throws IOException {
        var files = new LinkedHashMap<String, byte[]>();
        files.put("policy.pdf", textPdf());
        files.put("policy.txt", "TV warranty and power troubleshooting".getBytes(StandardCharsets.UTF_8));
        files.put("policy.md", "# Warranty\nTV power\n## HDMI\nCheck sound".getBytes(StandardCharsets.UTF_8));
        for (var file : files.entrySet()) {
            clearInvocations(embedding);
            var uploaded = upload(file.getKey(), file.getValue(), adminToken);
            assertThat(uploaded.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
            UUID id = UUID.fromString(uploaded.getBody().at("/data/id").asText());
            assertThat(uploaded.getBody().at("/data/status").asText()).isEqualTo("UPLOADED");
            var pending = db.queryForMap("select status,attempts,max_attempts from knowledge_ingestion_jobs where document_id=?", id);
            assertThat(pending.get("status")).isEqualTo("PENDING");
            assertThat(pending.get("attempts")).isEqualTo(0);
            assertThat(pending.get("max_attempts")).isEqualTo(3);
            verifyNoInteractions(embedding);
            worker.pollAndProcessNextJob();
            assertThat(db.queryForObject("select status from knowledge_documents where id=?", String.class, id)).isEqualTo("READY");
            assertThat(db.queryForObject("select published from knowledge_documents where id=?", Boolean.class, id)).isFalse();
            assertThat(db.queryForList("select vector_dims(embedding) from knowledge_chunks where document_id=?", Integer.class, id))
                    .isNotEmpty().allMatch(dimension -> dimension == 768);
            var pages = db.queryForList("select page_number from knowledge_chunks where document_id=?", Integer.class, id);
            if (file.getKey().endsWith("pdf")) assertThat(pages).containsOnly(2);
            else assertThat(pages).allMatch(Objects::isNull);
            String path = "/api/v1/knowledge/documents/" + id;
            assertThat(request(path, HttpMethod.GET, agentToken).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(request(path + "/publish", HttpMethod.POST, adminToken).getStatusCode()).isEqualTo(HttpStatus.OK);
            var detail = request(path, HttpMethod.GET, agentToken);
            assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(detail.getBody().at("/data/chunks").size()).isEqualTo(pages.size());
            assertThat(detail.getBody().at("/data/storageKey").isMissingNode()).isTrue();
        }
    }

    @Test
    void imageOnlyPdfIsAcceptedThenFailsWithAnExplicitCodeWithoutEmbedding() throws IOException {
        byte[] bytes;
        try (var pdf = new PDDocument(); var output = new ByteArrayOutputStream()) {
            var page = new PDPage();
            pdf.addPage(page);
            var image = LosslessFactory.createFromImage(pdf, new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB));
            try (var content = new PDPageContentStream(pdf, page)) { content.drawImage(image, 20, 20, 100, 100); }
            pdf.save(output);
            bytes = output.toByteArray();
        }
        var uploaded = upload("scanned.pdf", bytes, adminToken);
        assertThat(uploaded.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        UUID id = UUID.fromString(uploaded.getBody().at("/data/id").asText());
        UUID jobId = db.queryForObject("select id from knowledge_ingestion_jobs where document_id=?", UUID.class, id);
        assertThat(db.queryForObject("select status from knowledge_ingestion_jobs where id=?", String.class, jobId)).isEqualTo("PENDING");
        assertThat(db.queryForObject("select attempts from knowledge_ingestion_jobs where id=?", Integer.class, jobId)).isZero();
        worker.pollAndProcessNextJob();
        var detail = request("/api/v1/knowledge/documents/" + id, HttpMethod.GET, adminToken).getBody();
        assertThat(detail.at("/data/status").asText()).isEqualTo("FAILED");
        assertThat(detail.at("/data/failureCode").asText()).isEqualTo("UNSUPPORTED_SCANNED_PDF");
        assertThat(detail.at("/data/published").asBoolean()).isFalse();
        assertThat(detail.at("/data/chunkCount").asInt()).isZero();
        var failed = db.queryForMap("select status,attempts,lease_token,locked_until,last_error_code from knowledge_ingestion_jobs where id=?", jobId);
        assertThat(failed.get("status")).isEqualTo("FAILED");
        assertThat(failed.get("attempts")).isEqualTo(1);
        assertThat(failed.get("last_error_code")).isEqualTo("UNSUPPORTED_SCANNED_PDF");
        assertThat(failed.get("lease_token")).isNull();
        assertThat(failed.get("locked_until")).isNull();
        db.update("update knowledge_ingestion_jobs set next_run_at=now()-interval '1 second' where id=?", jobId);
        worker.pollAndProcessNextJob();
        assertThat(db.queryForObject("select attempts from knowledge_ingestion_jobs where id=?", Integer.class, jobId)).isEqualTo(1);
        assertThat(request("/api/v1/knowledge/documents/" + id + "/publish", HttpMethod.POST, adminToken).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        verifyNoInteractions(embedding);
    }

    @Test
    void actualMultipartRejectsSpoofedAndOversizedFilesAndAcceptsTheExactLimit() throws IOException {
        long initialJobs = db.queryForObject("select count(*) from knowledge_ingestion_jobs", Long.class);
        var spoofed = upload("fake.pdf", "MZ executable content".getBytes(StandardCharsets.UTF_8), adminToken);
        assertThat(spoofed.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(spoofed.getBody().at("/error/code").asText()).isEqualTo("UNSUPPORTED_FILE_TYPE");
        var invalidUtf8 = upload("invalid.md", new byte[]{(byte) 0xc3, 0x28}, adminToken);
        assertThat(invalidUtf8.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(invalidUtf8.getBody().at("/error/code").asText()).isEqualTo("UNSUPPORTED_FILE_TYPE");
        assertThat(upload("program.exe", "text disguised as executable".getBytes(StandardCharsets.UTF_8), adminToken).getStatusCode())
                .isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        var oversized = upload("large.txt", new byte[KnowledgeFileValidator.MAX_BYTES + 1], adminToken);
        assertThat(oversized.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(oversized.getBody().at("/error/code").asText()).isEqualTo("FILE_TOO_LARGE");
        assertThat(db.queryForObject("select count(*) from knowledge_documents where uploaded_by=?", Integer.class, adminId)).isZero();
        assertThat(db.queryForObject("select count(*) from knowledge_ingestion_jobs", Long.class)).isEqualTo(initialJobs);
        try (var files = Files.list(STORAGE)) { assertThat(files.count()).isZero(); }
        byte[] exact = new byte[KnowledgeFileValidator.MAX_BYTES];
        Arrays.fill(exact, (byte) 'a');
        assertThat(upload("exact.txt", exact, adminToken).getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        verifyNoInteractions(embedding);
    }

    @Test
    void privateSourcesHaveNoPublicOrBinaryDownloadRoute() throws IOException {
        var uploaded = upload("private.txt", "Private original source".getBytes(StandardCharsets.UTF_8), adminToken);
        assertThat(uploaded.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        UUID id = UUID.fromString(uploaded.getBody().at("/data/id").asText());
        String key = db.queryForObject("select storage_key from knowledge_documents where id=?", String.class, id);
        assertThat(STORAGE.resolve(key)).isRegularFile();
        for (String token : List.of(adminToken, agentToken)) {
            for (String path : List.of("/storage/knowledge/" + key, "/knowledge/" + key,
                    "/api/v1/knowledge/documents/" + id + "/download")) {
                assertThat(request(path, HttpMethod.GET, token).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            }
        }
        assertThat(upload("denied.txt", "Agent upload".getBytes(StandardCharsets.UTF_8), agentToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(db.queryForObject("select count(*) from knowledge_documents where uploaded_by=?", Integer.class, adminId)).isEqualTo(1);
        verifyNoInteractions(embedding);
    }
}
