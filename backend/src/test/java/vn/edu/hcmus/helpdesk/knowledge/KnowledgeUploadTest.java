package vn.edu.hcmus.helpdesk.knowledge;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.domain.*;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.*;
import vn.edu.hcmus.helpdesk.knowledge.port.FileStoragePort;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class KnowledgeUploadTest {
    @TempDir Path directory;
    private final KnowledgeFileValidator validator = new KnowledgeFileValidator();

    @Test
    void detectsContentAndRejectsSpoofedOrOversizedFiles() throws Exception {
        var text = new MockMultipartFile("file", "../../note.md", "application/octet-stream", "# TV\nLỗi nguồn".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var validated = validator.validate(text);
        assertThat(validated.filename()).isEqualTo("note.md");
        assertThat(validated.mimeType()).isEqualTo("text/markdown");
        var unsupported = List.of(
                new MockMultipartFile("file", "fake.pdf", "application/pdf", "fake".getBytes()),
                new MockMultipartFile("file", "broken.pdf", "application/pdf", "%PDF-not-a-document".getBytes()),
                new MockMultipartFile("file", "fake.txt", "text/plain", new byte[]{0, 1, 2}),
                new MockMultipartFile("file", "invalid.md", "text/markdown", new byte[]{(byte) 0xc3, 0x28}),
                new MockMultipartFile("file", "program.exe", "text/plain", "not supported".getBytes()));
        for (var file : unsupported) {
            assertThatThrownBy(() -> validator.validate(file)).isInstanceOfSatisfying(AppException.class, error -> {
                assertThat(error.getHttpStatus().value()).isEqualTo(415);
                assertThat(error.getErrorCode()).isEqualTo(ErrorCode.UNSUPPORTED_FILE_TYPE);
            });
        }
        assertThatThrownBy(() -> validator.validate(new MockMultipartFile("file", "big.txt", "text/plain", new byte[KnowledgeFileValidator.MAX_BYTES + 1])))
                .isInstanceOfSatisfying(AppException.class, error -> {
                    assertThat(error.getHttpStatus().value()).isEqualTo(413);
                    assertThat(error.getErrorCode()).isEqualTo(ErrorCode.FILE_TOO_LARGE);
                });
        try (var pdf = new PDDocument(); var output = new ByteArrayOutputStream()) {
            pdf.addPage(new PDPage());
            pdf.save(output);
            assertThat(validator.validate(new MockMultipartFile("file", "scan.pdf", "text/plain", output.toByteArray())).mimeType())
                    .isEqualTo("application/pdf");
        }
    }

    @Test
    void missingEmptyOrInvalidlyNamedFilesRemainValidationErrors() {
        var files = Arrays.asList(null,
                new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]),
                new MockMultipartFile("file", "", "text/plain", "content".getBytes()),
                new MockMultipartFile("file", "x".repeat(256), "text/plain", "content".getBytes()));
        for (var file : files) {
            assertThatThrownBy(() -> validator.validate(file)).isInstanceOfSatisfying(AppException.class, error -> {
                assertThat(error.getHttpStatus().value()).isEqualTo(400);
                assertThat(error.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
            });
        }
        try (var bigPdf = new PDDocument(); var output = new ByteArrayOutputStream()) {
            for (int i = 0; i < PdfBoxDocumentParser.MAX_PAGES + 1; i++) {
                bigPdf.addPage(new PDPage());
            }
            bigPdf.save(output);
            var overLimit = new MockMultipartFile("file", "many.pdf", "application/pdf", output.toByteArray());
            assertThatThrownBy(() -> validator.validate(overLimit)).isInstanceOfSatisfying(AppException.class, error -> {
                assertThat(error.getHttpStatus().value()).isEqualTo(400);
                assertThat(error.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
            });
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Test
    void sanitizesUnixWindowsAndUnicodeControlCharactersInOriginalNames() throws Exception {
        byte[] content = "# TV warranty".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        for (String filename : List.of("../../policy.md", "C:\\fakepath\\policy.md",
                "..\\..\\po\u0000li\tcy.md", "folder/po\r\nlicy.md", "po\u0085li\u009fcy.md")) {
            var file = validator.validate(new MockMultipartFile("file", filename, "application/x-msdownload", content));
            assertThat(file.filename()).isEqualTo("policy.md");
            assertThat(file.mimeType()).isEqualTo("text/markdown");
            assertThat(file.content()).containsExactly(content);
        }
    }

    @Test
    void storageRejectsPathsAndCleansOnlyOldUnreferencedFiles() throws Exception {
        var storage = new LocalPrivateFileStorageAdapter(directory.toString());
        storage.store("kept", new ByteArrayInputStream(new byte[]{1}));
        storage.store("orphan", new ByteArrayInputStream(new byte[]{2}));
        storage.store("recent", new ByteArrayInputStream(new byte[]{3}));
        Files.setLastModifiedTime(directory.resolve("kept"), FileTime.from(Instant.EPOCH));
        Files.setLastModifiedTime(directory.resolve("orphan"), FileTime.from(Instant.EPOCH));
        for (String key : Arrays.asList(null, "", "../secret", "..\\secret", "/absolute", "bad/key", "bad\u0000key")) {
            assertThatThrownBy(() -> storage.read(key)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> storage.store(key, new ByteArrayInputStream(new byte[]{9})))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        storage.removeOrphans(Set.of("kept"), Instant.now().minusSeconds(60));
        assertThat(directory.resolve("kept")).exists();
        assertThat(directory.resolve("recent")).exists();
        assertThat(directory.resolve("orphan")).doesNotExist();
        Files.createSymbolicLink(directory.resolve("link"), directory.resolve("kept"));
        assertThatThrownBy(() -> storage.read("link")).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> storage.store("link", new ByteArrayInputStream(new byte[]{9}))).isInstanceOf(IOException.class);
        assertThat(Files.readAllBytes(directory.resolve("kept"))).containsExactly((byte) 1);
    }

    @Test
    void storageRemovesInterruptedWritesAndNeverOverwritesExistingSources() throws Exception {
        var storage = new LocalPrivateFileStorageAdapter(directory.toString());
        storage.store("existing", new ByteArrayInputStream(new byte[]{1, 2}));
        assertThatThrownBy(() -> storage.store("existing", new ByteArrayInputStream(new byte[]{9})))
                .isInstanceOf(FileAlreadyExistsException.class);
        assertThat(Files.readAllBytes(directory.resolve("existing"))).containsExactly((byte) 1, (byte) 2);
        var broken = new InputStream() {
            private boolean first = true;
            @Override public int read() throws IOException {
                if (first) { first = false; return 42; }
                throw new IOException("fixture stream interrupted");
            }
        };
        assertThatThrownBy(() -> storage.store("interrupted", broken)).isInstanceOf(IOException.class);
        assertThat(directory.resolve("interrupted")).doesNotExist();
        assertThat(directory.resolve("existing")).exists();
    }

    @Test
    void uploadRecordsPendingJobAndRemovesFileAfterCommitFailure() throws Exception {
        var documents = mock(KnowledgeDocumentRepository.class);
        var jobs = mock(KnowledgeIngestionJobRepository.class);
        var storage = mock(FileStoragePort.class);
        var manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        var service = new KnowledgeApplicationService(documents, jobs, storage, validator, manager,
                mock(KnowledgeChunkRepository.class), mock(vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider.class),
                mock(KnowledgeDocumentVersionRepository.class), mock(KnowledgeFeedbackRepository.class),
                mock(KnowledgePublicSearchRepository.class), 0.72);
        var admin = new ActorPrincipal(UUID.randomUUID(), "admin@example.test", UserRole.ADMIN, true);
        var file = new MockMultipartFile("file", "note.txt", "text/plain", "Test upload".getBytes());
        var metadata = service.uploadDocument(admin, "  Chính sách  ", file);
        assertThat(metadata.status()).isEqualTo(DocumentStatus.UPLOADED);
        assertThat(metadata.published()).isFalse();
        assertThat(metadata.title()).isEqualTo("Chính sách");
        verify(jobs).save(argThat(job -> job.getDocumentId().equals(metadata.id())
                && job.getStatus() == KnowledgeIngestionJobStatus.PENDING && job.getAttempts() == 0 && job.getMaxAttempts() == 3));
        verify(storage, never()).deleteQuietly(any());
        doThrow(new IllegalStateException("commit failed")).when(manager).commit(any());
        assertThatThrownBy(() -> service.uploadDocument(admin, "Another", file)).hasMessage("commit failed");
        verify(storage).deleteQuietly(anyString());
        var agent = new ActorPrincipal(UUID.randomUUID(), "agent@example.test", UserRole.AGENT, true);
        assertThatThrownBy(() -> service.uploadDocument(agent, "No permission", file)).isInstanceOf(AppException.class);
        for (String badTitle : List.of("bad\u0000title", "bad\uFEFFtitle")) {
            assertThatThrownBy(() -> service.uploadDocument(admin, badTitle, file))
                    .isInstanceOfSatisfying(AppException.class, error -> {
                        assertThat(error.getHttpStatus().value()).isEqualTo(400);
                        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    });
        }
        verify(storage, times(2)).store(anyString(), any());
    }
}
