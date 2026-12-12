package vn.edu.hcmus.helpdesk.knowledge.infrastructure.ocr;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionException;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionWorker;
import vn.edu.hcmus.helpdesk.knowledge.port.PdfOcrPort;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verifyNoInteractions;

/** End-to-end PostgreSQL + pgvector tests for scanned PDF OCR ingestion, failure handling and publish gating. */
@SpringBootTest(properties = "app.knowledge.ingestion.poll-delay-ms=3600000")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeOcrIngestionPostgresTest {
    private static final Path STORAGE = createStorage();

    @Autowired KnowledgeApplicationService service;
    @Autowired KnowledgeIngestionWorker worker;
    @Autowired JdbcTemplate db;
    @SpyBean PdfOcrPort ocrPort;

    private ActorPrincipal admin;
    private ActorPrincipal agent;

    private static Path createStorage() {
        try { return Files.createTempDirectory("clarune-ocr-pg-"); }
        catch (IOException ex) { throw new IllegalStateException(ex); }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.storage.knowledge-dir", STORAGE::toString);
    }

    @BeforeEach
    void setup() {
        UUID adminId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        admin = new ActorPrincipal(adminId, adminId + "@example.test", UserRole.ADMIN, true);
        agent = new ActorPrincipal(agentId, agentId + "@example.test", UserRole.AGENT, true);
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture','Admin OCR','ADMIN')",
                adminId, admin.email());
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture','Agent OCR','AGENT')",
                agentId, agent.email());
    }

    @AfterEach
    void cleanup() throws Exception {
        reset(ocrPort);
        db.update("delete from knowledge_chunks where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_ingestion_jobs where document_id in(select id from knowledge_documents where uploaded_by=?)", admin.userId());
        db.update("delete from knowledge_documents where uploaded_by=?", admin.userId());
        db.update("delete from users where id in (?, ?)", admin.userId(), agent.userId());
        try (var files = Files.list(STORAGE)) {
            for (Path p : files.toList()) Files.deleteIfExists(p);
        }
    }

    @Test
    void readableScannedPdfBecomesReadyUnpublishedThenSearchableAfterAdminPublish() throws Exception {
        byte[] pdf = OcrTestPdfSamples.readableScannedPdf(
                "Chinh sach bao hanh Tivi Clarune\nThoi han bao hanh 24 thang toan quoc.",
                "Dieu kien doi tra trong 7 ngay\nGiu nguyen tem va hoa don mua hang."
        );
        UUID docId = service.uploadDocument(admin, "Scan Bao Hanh OCR",
                new MockMultipartFile("file", "scan-bao-hanh.pdf", "application/pdf", pdf)).id();

        worker.pollAndProcessNextJob();

        var doc = db.queryForMap("select status, published, failure_code from knowledge_documents where id=?", docId);
        assertThat(doc.get("status")).isEqualTo("READY");
        assertThat(doc.get("published")).isEqualTo(false);
        assertThat(doc.get("failure_code")).isNull();

        var pages = db.queryForList("select page_number from knowledge_chunks where document_id=? order by chunk_index",
                Integer.class, docId);
        assertThat(pages).containsExactly(1, 2);

        String expectedQuery = "Nội dung trích xuất OCR trang 1: Chính sách bảo hành sản phẩm điện tử Clarune áp dụng trong 24 tháng.";
        // Must NOT appear in search before Admin publishes
        assertThat(service.searchPublishedResults(agent, expectedQuery, 10))
                .noneMatch(hit -> hit.documentId().equals(docId));

        service.publish(admin, docId);

        var hitsAfterPublish = service.searchPublishedResults(agent, expectedQuery, 10);
        assertThat(hitsAfterPublish).anyMatch(hit -> hit.documentId().equals(docId));
    }

    @Test
    void blankScanAndOverPageLimitFailPermanentlyAndStayOutOfSearch() throws Exception {
        byte[] blankPdf = OcrTestPdfSamples.blankScannedPdf(1);
        UUID blankId = service.uploadDocument(admin, "Blank Scan",
                new MockMultipartFile("file", "blank.pdf", "application/pdf", blankPdf)).id();
        worker.pollAndProcessNextJob();

        var blankDoc = db.queryForMap("select status, published, failure_code from knowledge_documents where id=?", blankId);
        assertThat(blankDoc.get("status")).isEqualTo("FAILED");
        assertThat(blankDoc.get("published")).isEqualTo(false);
        assertThat(blankDoc.get("failure_code")).isEqualTo("OCR_NO_TEXT");
        assertThatThrownBy(() -> service.publish(admin, blankId))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.DOCUMENT_NOT_READY));

        byte[] overLimitPdf = OcrTestPdfSamples.blankScannedPdf(21);
        UUID overId = service.uploadDocument(admin, "Over 20 Pages Scan",
                new MockMultipartFile("file", "over21.pdf", "application/pdf", overLimitPdf)).id();
        worker.pollAndProcessNextJob();

        var overDoc = db.queryForMap("select status, failure_code from knowledge_documents where id=?", overId);
        assertThat(overDoc.get("status")).isEqualTo("FAILED");
        assertThat(overDoc.get("failure_code")).isEqualTo("OCR_PAGE_LIMIT_EXCEEDED");
        assertThat(db.queryForObject("select count(*) from knowledge_chunks where document_id in (?, ?)",
                Integer.class, blankId, overId)).isZero();
    }

    @Test
    void transientOcrFailureRetriesUpToThreeAttemptsAndNeverAppearsInSearch() throws Exception {
        byte[] pdf = OcrTestPdfSamples.readableScannedPdf("Chinh sach bao hanh Tivi Clarune");
        UUID docId = service.uploadDocument(admin, "Transient OCR Fail",
                new MockMultipartFile("file", "transient.pdf", "application/pdf", pdf)).id();

        doThrow(new KnowledgeIngestionException("OCR_FAILED", false)).when(ocrPort).extractText(any(), anyInt());

        for (int attempt = 1; attempt <= 3; attempt++) {
            db.update("update knowledge_ingestion_jobs set next_run_at=now() where document_id=?", docId);
            worker.pollAndProcessNextJob();
        }

        var doc = db.queryForMap("select status, failure_code from knowledge_documents where id=?", docId);
        assertThat(doc.get("status")).isEqualTo("FAILED");
        assertThat(doc.get("failure_code")).isEqualTo("OCR_FAILED");
        assertThat(db.queryForObject("select attempts from knowledge_ingestion_jobs where document_id=?",
                Integer.class, docId)).isEqualTo(3);
        assertThat(db.queryForObject("select count(*) from knowledge_chunks where document_id=?",
                Integer.class, docId)).isZero();
    }

    @Test
    void nativeTextPdfStillUsesLegacyPathWithoutCallingOcr() throws Exception {
        byte[] nativePdf = OcrTestPdfSamples.nativeTextPdf("Chinh sach doi tra TV trong 7 ngay");
        UUID docId = service.uploadDocument(admin, "Native Text PDF",
                new MockMultipartFile("file", "native.pdf", "application/pdf", nativePdf)).id();
        worker.pollAndProcessNextJob();

        assertThat(db.queryForObject("select status from knowledge_documents where id=?", String.class, docId))
                .isEqualTo("READY");
        verifyNoInteractions(ocrPort);
    }
}
