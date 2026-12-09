package vn.edu.hcmus.helpdesk.knowledge.application;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.hcmus.helpdesk.common.api.PageResponse;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeDocumentDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeDocumentDetailDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeArticleRequest;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeVersionDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeVotesDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeFeedbackRequest;
import vn.edu.hcmus.helpdesk.knowledge.api.PublicArticleDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeDocumentDetailDto.ChunkDto;
import vn.edu.hcmus.helpdesk.common.api.PageResponse.PageMetadata;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocument;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeIngestionJob;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.*;
import vn.edu.hcmus.helpdesk.knowledge.port.FileStoragePort;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.KnowledgeRetriever;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;
import vn.edu.hcmus.helpdesk.knowledge.domain.DocumentStatus;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeIngestionJobStatus;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocumentVersion;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeSourceType;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.UUID;
import java.util.List;
import java.util.Collection;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

/** Coordinates document ingestion, administrator lifecycle actions and role-filtered retrieval. */
@Service
public class KnowledgeApplicationService implements KnowledgeRetriever {
    private final KnowledgeDocumentRepository documents;
    private final KnowledgeIngestionJobRepository jobs;
    private final FileStoragePort storage;
    private final KnowledgeFileValidator validator;
    private final TransactionTemplate transactions;
    private final KnowledgeChunkRepository chunks;
    private final EmbeddingProvider embedding;
    private final KnowledgeDocumentVersionRepository versions;
    private final KnowledgeFeedbackRepository feedback;
    private final KnowledgePublicSearchRepository publicSearch;
    private final double minSimilarity;

    public KnowledgeApplicationService(KnowledgeDocumentRepository documents, KnowledgeIngestionJobRepository jobs,
            FileStoragePort storage, KnowledgeFileValidator validator, PlatformTransactionManager manager,
            KnowledgeChunkRepository chunks, EmbeddingProvider embedding, KnowledgeDocumentVersionRepository versions,
            KnowledgeFeedbackRepository feedback, KnowledgePublicSearchRepository publicSearch,
            @Value("${app.ai.min-similarity:0.72}") double minSimilarity) {
        this.documents = documents;
        this.jobs = jobs;
        this.storage = storage;
        this.validator = validator;
        this.chunks = chunks;
        this.embedding = embedding;
        this.versions = versions;
        this.feedback = feedback;
        this.publicSearch = publicSearch;
        this.minSimilarity = minSimilarity;
        transactions = new TransactionTemplate(manager);
        transactions.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRES_NEW);
        transactions.setTimeout(10);
    }

    /** Atomically registers DB-backed content, its first immutable snapshot and a pending job. */
    @Transactional(timeout = 10)
    public KnowledgeDocumentDto createArticle(ActorPrincipal actor, KnowledgeArticleRequest request) {
        requireStaff(actor);
        requireAdmin(actor);
        byte[] content = articleBytes(request.content());
        Instant now = Instant.now();
        var document = KnowledgeDocument.authored(request.title().strip(), request.content(), request.category().strip(),
                normalizedTags(request.tags()), content.length, sha256(content), actor.userId(), now);
        documents.save(document);
        versions.save(KnowledgeDocumentVersion.snapshot(document, actor.userId(), now));
        jobs.save(KnowledgeIngestionJob.pending(document.getId(), now));
        return KnowledgeDocumentDto.from(document);
    }

    /** Replaces the active job under lifecycle/job/document locks and keeps previous snapshots. */
    @Transactional(timeout = 10)
    public KnowledgeDocumentDto updateArticle(ActorPrincipal actor, UUID id, KnowledgeArticleRequest request) {
        requireStaff(actor);
        requireAdmin(actor);
        byte[] content = articleBytes(request.content());
        documents.lockLifecycle(id);
        var lockedJobs = jobs.lockByDocumentId(id);
        var document = documents.lockById(id).orElseThrow(() -> AppException.notFound("Không tìm thấy bài viết"));
        Instant now = Instant.now();
        document.reviseArticle(request.title().strip(), request.content(), request.category().strip(),
                normalizedTags(request.tags()), content.length, sha256(content), now);
        for (var job : lockedJobs) {
            if (job.getStatus() == KnowledgeIngestionJobStatus.PENDING || job.getStatus() == KnowledgeIngestionJobStatus.RUNNING) {
                job.handleFailure("DOCUMENT_UPDATED", true, now);
            }
        }
        // Hibernate inserts precede updates, so release the active-job unique key before inserting its replacement.
        jobs.flush();
        versions.save(KnowledgeDocumentVersion.snapshot(document, actor.userId(), now));
        jobs.save(KnowledgeIngestionJob.pending(id, now));
        return KnowledgeDocumentDto.from(document);
    }

    /** Holds visibility stable while staff read the exact history contract expected by the frontend. */
    @Transactional(timeout = 10)
    public List<KnowledgeVersionDto> listVersions(ActorPrincipal actor, UUID id) {
        requireStaff(actor);
        var document = documents.lockForRead(id).orElseThrow(() -> AppException.notFound("Không tìm thấy bài viết"));
        if (document.getSourceType() != KnowledgeSourceType.WEB_EDITOR || (!actor.isAdmin() && !document.isQueryableByAgent())) {
            throw AppException.notFound("Bài viết không còn khả dụng");
        }
        return versions.findHistory(id).stream().map(row -> new KnowledgeVersionDto(row.getVersionNumber(), row.getTitle(),
                row.getContent(), row.getCreatedByName(), row.getCreatedAt())).toList();
    }

    private static byte[] articleBytes(String content) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > KnowledgeFileValidator.MAX_BYTES) {
            throw new AppException(ErrorCode.FILE_TOO_LARGE, "Nội dung bài viết vượt quá 10 MiB", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        return bytes;
    }

    private static String[] normalizedTags(List<String> values) {
        var tags = new LinkedHashMap<String, String>();
        for (String value : values) {
            String tag = value.strip();
            if (!tag.isEmpty()) tags.putIfAbsent(tag.toLowerCase(Locale.ROOT), tag);
        }
        return tags.values().toArray(String[]::new);
    }

    /** Stores the source and atomically records a document and initial ingestion job. */
    public KnowledgeDocumentDto uploadDocument(ActorPrincipal actor, String title, MultipartFile file) {
        requireStaff(actor);
        requireAdmin(actor);
        if (title == null || title.isBlank() || title.strip().length() > 200) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Tiêu đề phải có từ 1 đến 200 ký tự");
        }
        String key = UUID.randomUUID().toString();
        try {
            var validated = validator.validate(file);
            storage.store(key, new ByteArrayInputStream(validated.content()));
            try {
                return transactions.execute(transaction -> {
                    Instant now = Instant.now();
                    var document = KnowledgeDocument.uploaded(title.strip(), validated.filename(), key,
                            validated.mimeType(), validated.content().length, sha256(validated.content()), actor.userId(), now);
                    documents.save(document);
                    jobs.save(KnowledgeIngestionJob.pending(document.getId(), now));
                    return KnowledgeDocumentDto.from(document);
                });
            } catch (RuntimeException exception) {
                storage.deleteQuietly(key);
                throw exception;
            }
        } catch (IOException exception) {
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Không thể lưu tài liệu, vui lòng thử lại", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /** Returns the administrator document ledger with bounded and stable pagination. */
    @Transactional(readOnly = true)
    public PageResponse<KnowledgeDocumentDto> listDocuments(ActorPrincipal actor, int page, int size,
            String category, String tag, String status, String query) {
        requireStaff(actor);
        requireAdmin(actor);
        category = normalizedFilter(category, 100);
        tag = normalizedFilter(tag, 50);
        status = normalizedFilter(status, 20);
        query = normalizedFilter(query, 4000);
        if (status != null) {
            try { DocumentStatus.valueOf(status); }
            catch (IllegalArgumentException exception) {
                throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Trạng thái tài liệu không hợp lệ");
            }
        }
        String pattern = query == null ? null : "%" + query.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        return PageResponse.from(documents.findLedger(category, tag, status, pattern, pageable).map(KnowledgeDocumentDto::from));
    }

    private static String normalizedFilter(String value, int maxLength) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.strip();
        if (normalized.length() > maxLength || normalized.indexOf('\0') >= 0) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Bộ lọc tài liệu không hợp lệ");
        }
        return normalized;
    }

    /** Hides unpublished or archived metadata from agents, including after a stale search click. */
    @Transactional(readOnly = true)
    public KnowledgeDocumentDto getDocument(ActorPrincipal actor, UUID id) {
        requireStaff(actor);
        var document = documents.findById(id).orElseThrow(() -> AppException.notFound("Tài liệu không còn khả dụng"));
        requireDocumentAccess(actor, document);
        return KnowledgeDocumentDto.from(document);
    }

    /** Counts each valid read under a write lock so visibility and metrics commit together. */
    @Transactional(timeout = 10)
    public KnowledgeDocumentDetailDto getDocumentDetail(ActorPrincipal actor, UUID id, int page, int size) {
        requireEnabledActor(actor);
        if (page < 0 || size < 1 || size > 100) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "chunkPage phải ≥ 0, chunkSize từ 1–100");
        }
        var document = documents.lockById(id).orElseThrow(() -> AppException.notFound("Tài liệu không còn khả dụng"));
        requireDocumentAccess(actor, document);
        document.recordView();
        var sections = chunks.findByDocumentIdAndDocumentVersion(id, document.getCurrentVersion(),
                PageRequest.of(page, size, Sort.by("chunkIndex")));
        var sectionDtos = new ArrayList<ChunkDto>();
        for (int index = 0; index < sections.getNumberOfElements(); index++) {
            var section = sections.getContent().get(index);
            sectionDtos.add(new ChunkDto(section.getId(), Math.toIntExact(sections.getPageable().getOffset() + index),
                    section.getPageNumber(), section.getContent()));
        }
        var job = jobs.findFirstByDocumentIdOrderByCreatedAtDesc(id);
        return new KnowledgeDocumentDetailDto(KnowledgeDocumentDto.from(document),
                sectionDtos, sections.getTotalElements(),
                new PageMetadata(sections.getNumber(), sections.getSize(), sections.getTotalElements(), sections.getTotalPages()),
                job.map(KnowledgeIngestionJob::getAttempts).orElse(0),
                job.map(KnowledgeIngestionJob::getMaxAttempts).orElse(3), document.getMarkdownContent(),
                readVotes(id, actor.userId()));
    }

    /** Serializes votes with lifecycle writers, then upserts and counts inside the same transaction. */
    @Transactional(timeout = 10)
    public KnowledgeVotesDto sendFeedback(ActorPrincipal actor, UUID id, KnowledgeFeedbackRequest request) {
        requireEnabledActor(actor);
        var document = documents.lockById(id).orElseThrow(() -> AppException.notFound("Tài liệu không còn khả dụng"));
        requireDocumentAccess(actor, document);
        if (!document.isQueryableByAgent()) throw AppException.notFound("Tài liệu không còn khả dụng");
        feedback.upsert(id, actor.userId(), request.helpful());
        return readVotes(id, actor.userId());
    }

    /** Uses the same aggregate and actor-specific mapping for detail and feedback responses. */
    private KnowledgeVotesDto readVotes(UUID documentId, UUID userId) {
        var votes = feedback.readVotes(documentId, userId);
        return new KnowledgeVotesDto(votes.helpfulCount(), votes.notHelpfulCount(), votes.myVote());
    }

    /** Publishes a locked READY document. */
    @Transactional(timeout = 10)
    public KnowledgeDocumentDto publish(ActorPrincipal actor, UUID id) {
        requireStaff(actor);
        requireAdmin(actor);
        var document = documents.lockById(id).orElseThrow(() -> AppException.notFound("Không tìm thấy tài liệu"));
        document.publish(Instant.now());
        return KnowledgeDocumentDto.from(document);
    }

    /** Cancels active ingestion before archiving, using the worker's job-before-document lock order. */
    @Transactional(timeout = 10)
    public KnowledgeDocumentDto archive(ActorPrincipal actor, UUID id) {
        requireStaff(actor);
        requireAdmin(actor);
        documents.lockLifecycle(id);
        var lockedJobs = jobs.lockByDocumentId(id);
        var document = documents.lockById(id).orElseThrow(() -> AppException.notFound("Không tìm thấy tài liệu"));
        Instant now = Instant.now();
        for (var job : lockedJobs) {
            if (job.getStatus() == KnowledgeIngestionJobStatus.PENDING || job.getStatus() == KnowledgeIngestionJobStatus.RUNNING) {
                job.handleFailure("DOCUMENT_ARCHIVED", true, now);
            }
        }
        document.archive(now);
        return KnowledgeDocumentDto.from(document);
    }

    /** Retries a FAILED document through its existing job without resetting attempts. */
    @Transactional(timeout = 10)
    public KnowledgeDocumentDto retry(ActorPrincipal actor, UUID id) {
        requireStaff(actor);
        requireAdmin(actor);
        documents.lockLifecycle(id);
        var lockedJobs = jobs.lockByDocumentId(id);
        var document = documents.lockById(id).orElseThrow(() -> AppException.notFound("Không tìm thấy tài liệu"));
        if (document.getStatus() != DocumentStatus.FAILED) {
            throw AppException.conflict(ErrorCode.DOCUMENT_NOT_READY, "Chỉ thử lại tài liệu xử lý thất bại");
        }
        var job = lockedJobs.stream().max(Comparator.comparing(KnowledgeIngestionJob::getCreatedAt))
                .orElseThrow(() -> AppException.conflict(ErrorCode.DOCUMENT_NOT_READY, "Không tìm thấy tác vụ xử lý"));
        job.retry(Instant.now());
        document.markProcessing();
        return KnowledgeDocumentDto.from(document);
    }

    /** Embeds nonempty queries outside transactions; blank queries only list recent public articles. */
    @Transactional(propagation = Propagation.NEVER)
    public List<PublicArticleDto> searchPublic(ActorPrincipal actor, String query, int limit) {
        requireEnabledActor(actor);
        if (limit < 1 || limit > 20 || (query != null && (query.length() > 4000 || query.indexOf('\0') >= 0))) {
            throw AppException.badRequest(ErrorCode.INVALID_REQUEST, "Truy vấn tối đa 4000 ký tự, không chứa NUL; limit 1–20");
        }
        String normalized = query == null ? "" : query.strip();
        if (normalized.isEmpty()) return transactions.execute(transaction -> publicSearch.newest(actor.userId(), limit));
        float[] vector = embedQuery(normalized);
        return transactions.execute(transaction -> publicSearch.search(actor.userId(), normalized, vector, limit));
    }

    /** Uses the same retrieval contract for the HTTP endpoint and Module AI. */
    @Transactional(propagation = Propagation.NEVER)
    public List<RetrievedChunk> searchPublished(ActorPrincipal actor, String query, int limit) {
        return search(query, actor, limit, minSimilarity);
    }

    /** Embeds once outside a transaction, then filters eligible sources before vector ranking and top-k. */
    @Override
    @Transactional(propagation = Propagation.NEVER)
    public List<RetrievedChunk> search(String query, ActorPrincipal actor, int limit, double threshold) {
        requireStaff(actor);
        if (query == null || query.isBlank() || query.length() > 4000 || limit < 1 || limit > 20
                || !Double.isFinite(threshold) || threshold < 0 || threshold > 1) {
            throw AppException.badRequest(ErrorCode.INVALID_REQUEST, "Truy vấn tối đa 4000 ký tự, limit 1–20, similarity 0–1");
        }
        float[] vector = embedQuery(query.strip());
        return transactions.execute(transaction -> chunks.searchPublished(Arrays.toString(vector),
                actor.role().name(), limit, threshold).stream().map(row -> new RetrievedChunk(row.getChunkId(),
                row.getDocumentId(), row.getDocumentTitle(), row.getChunkIndex(), row.getPageNumber(),
                row.getContent(), row.getSimilarityScore())).toList());
    }

    /** Applies the same fixed-dimensional provider validation to internal and public retrieval. */
    private float[] embedQuery(String query) {
        var vector = embedding.embed(query);
        if (vector == null || !vector.isValid()) {
            throw new AppException(ErrorCode.AI_PROVIDER_ERROR, "Vector tìm kiếm không hợp lệ", HttpStatus.BAD_GATEWAY);
        }
        return vector.vector();
    }

    /** Holds shared document locks through the caller's AI-save transaction, preventing archive races. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean areChunksStillPublishable(Collection<UUID> chunkIds) {
        if (chunkIds == null || chunkIds.isEmpty() || chunkIds.stream().anyMatch(Objects::isNull)) return false;
        var ids = List.copyOf(new HashSet<>(chunkIds));
        var documentIds = chunks.findDocumentIds(ids);
        if (documentIds.isEmpty()) return false;
        documents.lockForSources(documentIds);
        return chunks.countPublishable(ids) == ids.size();
    }

    private static void requireEnabledActor(ActorPrincipal actor) {
        if (actor == null) throw AppException.unauthorized(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập");
        if (!actor.enabled()) throw AppException.forbidden(ErrorCode.ACCOUNT_DISABLED, "Tài khoản đã bị vô hiệu hóa");
    }

    private static void requireDocumentAccess(ActorPrincipal actor, KnowledgeDocument document) {
        boolean readable = actor.isAdmin() || (actor.isAgent() && document.isQueryableByAgent())
                || (actor.isCustomer() && document.isQueryableByCustomer());
        if (!readable) throw AppException.notFound("Tài liệu không còn khả dụng");
    }

    private static void requireStaff(ActorPrincipal actor) {
        requireEnabledActor(actor);
        if (!actor.isAdmin() && !actor.isAgent()) {
            throw AppException.forbidden(ErrorCode.FORBIDDEN, "Chức năng dành cho Nhân viên và Quản trị viên");
        }
    }

    private static void requireAdmin(ActorPrincipal actor) {
        if (!actor.isAdmin()) throw AppException.forbidden(ErrorCode.FORBIDDEN, "Chỉ Quản trị viên được quản lý tài liệu");
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
