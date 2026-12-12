package vn.edu.hcmus.helpdesk.knowledge.application;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.hcmus.helpdesk.common.api.CursorCodec;
import vn.edu.hcmus.helpdesk.common.api.CursorPageResponse;
import vn.edu.hcmus.helpdesk.common.api.PageResponse;
import vn.edu.hcmus.helpdesk.common.api.PageResponse.PageMetadata;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.knowledge.api.AgentDocumentDetailDto;
import vn.edu.hcmus.helpdesk.knowledge.api.CustomerArticleDetailDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeArticleRequest;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeDocumentDetailDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeDocumentDetailDto.ChunkDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeDocumentDetailView;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeDocumentDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeFeedbackRequest;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeVersionDto;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeVotesDto;
import vn.edu.hcmus.helpdesk.knowledge.api.PublicArticleDto;
import vn.edu.hcmus.helpdesk.knowledge.domain.DocumentStatus;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocument;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocumentVersion;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeIngestionJob;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeIngestionJobStatus;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeSourceType;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeChunkRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeDocumentRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeDocumentVersionRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeFeedbackRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeFileValidator;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionJobRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgePublicSearchRepository;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.FileStoragePort;
import vn.edu.hcmus.helpdesk.knowledge.port.KnowledgeRetriever;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** Coordinates document ingestion, administrator lifecycle actions and role-filtered retrieval. */
@Service
public class KnowledgeApplicationService implements KnowledgeRetriever {
    private static final int PUBLIC_SEARCH_MAX_QUERY_LENGTH = 500;
    private static final int EMBEDDING_CACHE_MAX_ENTRIES = 256;
    private static final long EMBEDDING_CACHE_TTL_NANOS = TimeUnit.MINUTES.toNanos(5);
    private static final long RATE_LIMIT_WINDOW_NANOS = TimeUnit.MINUTES.toNanos(1);
    private static final Pattern SOURCE_LINK = Pattern.compile(
            "^\\h*(?:\\*\\*)?(?:Nguồn|Source)(?:\\*\\*)?\\h*[:—–-]\\h*"
                    + "(?:\\[[^\\]\\r\\n]+]\\()?((?i:https?)://[^\\s<>()]+)",
            Pattern.MULTILINE | Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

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
    private final int publicSearchRpm;
    private final double publicSearchMinVectorSimilarity;
    private final Semaphore publicSearchSlots;
    private final Map<UUID, ArrayDeque<Long>> publicSearchRequests = new HashMap<>();
    private final Map<String, CachedEmbedding> publicQueryCache = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CachedEmbedding> eldest) {
            return size() > EMBEDDING_CACHE_MAX_ENTRIES;
        }
    };

    private record CachedEmbedding(float[] vector, long expiresAtNanos) {}

    public record SearchResultView(UUID chunkId, UUID documentId, String documentTitle,
                                   int chunkIndex, Integer pageNumber, String excerpt,
                                   double similarityScore, String category, List<String> tags) {}

    public KnowledgeApplicationService(KnowledgeDocumentRepository documents, KnowledgeIngestionJobRepository jobs,
            FileStoragePort storage, KnowledgeFileValidator validator, PlatformTransactionManager manager,
            KnowledgeChunkRepository chunks, EmbeddingProvider embedding, KnowledgeDocumentVersionRepository versions,
            KnowledgeFeedbackRepository feedback, KnowledgePublicSearchRepository publicSearch,
            double minSimilarity) {
        this(documents, jobs, storage, validator, manager, chunks, embedding, versions, feedback, publicSearch,
                minSimilarity, 30, 4, 0.55);
    }

    @Autowired
    public KnowledgeApplicationService(KnowledgeDocumentRepository documents, KnowledgeIngestionJobRepository jobs,
            FileStoragePort storage, KnowledgeFileValidator validator, PlatformTransactionManager manager,
            KnowledgeChunkRepository chunks, EmbeddingProvider embedding, KnowledgeDocumentVersionRepository versions,
            KnowledgeFeedbackRepository feedback, KnowledgePublicSearchRepository publicSearch,
            @Value("${app.ai.min-similarity:0.72}") double minSimilarity,
            @Value("${app.knowledge.public-search.requests-per-minute:30}") int publicSearchRpm,
            @Value("${app.knowledge.public-search.concurrency:4}") int publicSearchConcurrency,
            @Value("${app.knowledge.public-search.min-vector-similarity:0.55}") double publicSearchMinVectorSimilarity) {
        if (publicSearchRpm < 1 || publicSearchConcurrency < 1
                || !Double.isFinite(publicSearchMinVectorSimilarity)
                || publicSearchMinVectorSimilarity < 0 || publicSearchMinVectorSimilarity > 1) {
            throw new IllegalArgumentException("Invalid public-search configuration");
        }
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
        this.publicSearchRpm = publicSearchRpm;
        this.publicSearchMinVectorSimilarity = publicSearchMinVectorSimilarity;
        this.publicSearchSlots = new Semaphore(publicSearchConcurrency);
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
        if (request.expectedVersion() != null && request.expectedVersion() < 1) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Phiên bản kỳ vọng phải >= 1");
        }
        byte[] content = articleBytes(request.content());
        documents.lockLifecycle(id);
        var lockedJobs = jobs.lockByDocumentId(id);
        var document = documents.lockById(id).orElseThrow(() -> AppException.notFound("Không tìm thấy bài viết"));
        if (request.expectedVersion() != null && !request.expectedVersion().equals(document.getCurrentVersion())) {
            throw AppException.conflict(ErrorCode.CONFLICT,
                    "Bài viết đã được cập nhật lên phiên bản " + document.getCurrentVersion() + ". Vui lòng tải lại.");
        }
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

    /** Holds visibility stable while staff read only the history versions permitted for their role. */
    @Transactional(timeout = 10)
    public List<KnowledgeVersionDto> listVersions(ActorPrincipal actor, UUID id) {
        requireStaff(actor);
        var document = documents.lockForRead(id).orElseThrow(() -> AppException.notFound("Không tìm thấy bài viết"));
        if (document.getSourceType() != KnowledgeSourceType.WEB_EDITOR || (!actor.isAdmin() && !document.isQueryableByAgent())) {
            throw AppException.notFound("Bài viết không còn khả dụng");
        }
        var rows = actor.isAdmin() ? versions.findHistory(id) : versions.findPublishedHistory(id);
        return rows.stream().map(row -> new KnowledgeVersionDto(row.getVersionNumber(), row.getTitle(),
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
        if (title == null || title.isBlank() || title.indexOf('\0') >= 0 || title.indexOf('\uFEFF') >= 0
                || title.strip().length() > 200) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Tiêu đề phải có từ 1 đến 200 ký tự và không chứa ký tự điều khiển");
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

    /** Returns role-appropriate detail under FOR SHARE; counts views atomically in a separate transaction. */
    @Transactional(propagation = Propagation.NEVER)
    public KnowledgeDocumentDetailView getDocumentDetailView(ActorPrincipal actor, UUID id, int page, int size) {
        requireEnabledActor(actor);
        if (page < 0 || size < 1 || size > 100) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "chunkPage phải ≥ 0, chunkSize từ 1–100");
        }
        record ReadSnapshot(KnowledgeDocument document, boolean countView, List<ChunkDto> chunks,
                            long chunkCount, PageMetadata chunkPage, int attempts, int maxAttempts,
                            KnowledgeVotesDto votes) {}

        ReadSnapshot snapshot = transactions.execute(status -> {
            var document = documents.lockForRead(id).orElseThrow(() -> AppException.notFound("Tài liệu không còn khả dụng"));
            requireDocumentAccess(actor, document);
            KnowledgeVotesDto votes = readVotes(id, actor.userId());
            boolean countView = !actor.isAdmin() && document.isQueryableByAgent() && page == 0;
            if (actor.isCustomer()) {
                return new ReadSnapshot(document, countView, List.of(), 0L, null, 0, 0, votes);
            }
            var sections = chunks.findByDocumentIdAndDocumentVersion(id, document.getCurrentVersion(),
                    PageRequest.of(page, size, Sort.by("chunkIndex")));
            var sectionDtos = new ArrayList<ChunkDto>();
            for (int index = 0; index < sections.getNumberOfElements(); index++) {
                var section = sections.getContent().get(index);
                sectionDtos.add(new ChunkDto(section.getId(),
                        Math.toIntExact(sections.getPageable().getOffset() + index),
                        section.getPageNumber(), section.getContent()));
            }
            PageMetadata chunkPage = new PageMetadata(sections.getNumber(), sections.getSize(),
                    sections.getTotalElements(), sections.getTotalPages());
            if (actor.isAgent()) {
                return new ReadSnapshot(document, countView, sectionDtos, sections.getTotalElements(), chunkPage, 0, 0, votes);
            }
            var job = jobs.findFirstByDocumentIdOrderByCreatedAtDesc(id);
            return new ReadSnapshot(document, false, sectionDtos, sections.getTotalElements(), chunkPage,
                    job.map(KnowledgeIngestionJob::getAttempts).orElse(0),
                    job.map(KnowledgeIngestionJob::getMaxAttempts).orElse(3), votes);
        });

        long viewCount = snapshot.document().getViewCount();
        if (snapshot.countView()) {
            Long updatedViews = transactions.execute(status -> documents.incrementViewCount(id).orElse(null));
            if (updatedViews != null) {
                viewCount = updatedViews;
            }
        }

        KnowledgeDocument doc = snapshot.document();
        if (actor.isCustomer()) {
            return CustomerArticleDetailDto.from(doc, viewCount, snapshot.votes());
        }
        if (actor.isAgent()) {
            return AgentDocumentDetailDto.from(doc, viewCount, snapshot.chunks(),
                    snapshot.chunkCount(), snapshot.chunkPage(), snapshot.votes());
        }
        KnowledgeDocumentDto adminDoc = new KnowledgeDocumentDto(
                doc.getId(), doc.getTitle(), doc.getOriginalFilename(), doc.getMimeType(),
                doc.getSizeBytes(), doc.getStatus(), doc.isPublished(), doc.getUploadedBy(),
                doc.getFailureCode(), doc.getPublishedAt(), doc.getArchivedAt(),
                doc.getCreatedAt(), doc.getUpdatedAt(), doc.getCategory(),
                List.of(doc.getTags()), viewCount, doc.getCurrentVersion());
        return new KnowledgeDocumentDetailDto(adminDoc, snapshot.chunks(), snapshot.chunkCount(),
                snapshot.chunkPage(), snapshot.attempts(), snapshot.maxAttempts(),
                doc.getMarkdownContent(), snapshot.votes());
    }

    /** Java-facing full detail helper for Admin/test callers; uses FOR SHARE and does not inflate Admin views. */
    @Transactional(propagation = Propagation.NEVER)
    public KnowledgeDocumentDetailDto getDocumentDetail(ActorPrincipal actor, UUID id, int page, int size) {
        KnowledgeDocumentDetailView view = getDocumentDetailView(actor, id, page, size);
        if (view instanceof KnowledgeDocumentDetailDto full) {
            return full;
        }
        throw AppException.forbidden(ErrorCode.FORBIDDEN, "Chỉ Quản trị viên được đọc chi tiết đầy đủ");
    }

    /** Serializes votes with lifecycle writers via FOR SHARE, allowing concurrent readers and votes. */
    @Transactional(timeout = 10)
    public KnowledgeVotesDto sendFeedback(ActorPrincipal actor, UUID id, KnowledgeFeedbackRequest request) {
        requireFeedbackAccess(actor, id);
        feedback.upsert(id, actor.userId(), request.helpful());
        return readVotes(id, actor.userId());
    }

    @Transactional(timeout = 10)
    public KnowledgeVotesDto removeFeedback(ActorPrincipal actor, UUID id) {
        requireFeedbackAccess(actor, id);
        feedback.deleteVote(id, actor.userId());
        return readVotes(id, actor.userId());
    }

    private void requireFeedbackAccess(ActorPrincipal actor, UUID id) {
        requireEnabledActor(actor);
        var document = documents.lockForRead(id).orElseThrow(() -> AppException.notFound("Tài liệu không còn khả dụng"));
        requireDocumentAccess(actor, document);
        if (!document.isQueryableByAgent()) throw AppException.notFound("Tài liệu không còn khả dụng");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> findCitationOrigin(UUID chunkId) {
        return chunks.findCitationSourceText(chunkId)
                .flatMap(text -> SOURCE_LINK.matcher(text).results()
                        .map(match -> match.group(1)).filter(KnowledgeApplicationService::isSourceUrl).findFirst());
    }

    private static boolean isSourceUrl(String value) {
        try {
            URI url = URI.create(value);
            return url.getHost() != null && url.getRawUserInfo() == null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    /** Uses the same aggregate and actor-specific mapping for detail and feedback responses. */
    private KnowledgeVotesDto readVotes(UUID documentId, UUID userId) {
        var votes = feedback.readVotes(documentId, userId);
        return new KnowledgeVotesDto(votes.helpfulCount(), votes.notHelpfulCount(), votes.myVote());
    }

    /** Publishes a locked READY document and marks the published version timestamp for web articles. */
    @Transactional(timeout = 10)
    public KnowledgeDocumentDto publish(ActorPrincipal actor, UUID id) {
        requireStaff(actor);
        requireAdmin(actor);
        var document = documents.lockById(id).orElseThrow(() -> AppException.notFound("Không tìm thấy tài liệu"));
        Instant now = Instant.now();
        document.publish(now);
        if (document.getSourceType() == KnowledgeSourceType.WEB_EDITOR) {
            versions.findByDocumentIdAndVersionNo(id, document.getCurrentVersion())
                    .ifPresent(version -> version.markPublished(now));
        }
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

    @Transactional(propagation = Propagation.NEVER)
    public List<PublicArticleDto> searchPublic(ActorPrincipal actor, String query, int limit) {
        return searchPublic(actor, query, null, limit);
    }

    /** Embeds nonempty queries outside transactions with rate-limit, concurrency cap, and TTL cache. */
    @Transactional(propagation = Propagation.NEVER)
    public List<PublicArticleDto> searchPublic(ActorPrincipal actor, String query, String category, int limit) {
        String normalizedCategory = validatePublicSearchParams(actor, query, category, limit);
        String normalized = query == null ? "" : query.strip();
        if (normalized.isEmpty()) {
            return transactions.execute(transaction -> publicSearch.newest(actor.userId(), normalizedCategory, limit));
        }
        enforcePublicSearchQuota(actor.userId());
        float[] vector = resolvePublicQueryEmbedding(normalized);
        return transactions.execute(transaction -> publicSearch.search(actor.userId(), normalized,
                normalizedCategory, vector, limit, publicSearchMinVectorSimilarity));
    }

    /** Keyset cursor variant of public article browsing/search for infinite scroll in Hỏi đáp. */
    @Transactional(propagation = Propagation.NEVER)
    public CursorPageResponse<PublicArticleDto> searchPublicCursor(
            ActorPrincipal actor, String query, String category, String cursor, int limit) {
        String normalizedCategory = validatePublicSearchParams(actor, query, category, limit);
        String normalized = query == null ? "" : query.strip();
        boolean hasCursor = cursor != null && !cursor.isBlank();
        if (normalized.isEmpty()) {
            Instant cursorUpdatedAt = null;
            UUID cursorId = null;
            if (hasCursor) {
                String[] parts = CursorCodec.decode(cursor, 4);
                if (!"N".equals(parts[0])) {
                    throw CursorCodec.invalidCursor();
                }
                cursorUpdatedAt = CursorCodec.parseInstant(parts[1], parts[2]);
                cursorId = CursorCodec.parseUuid(parts[3]);
            }
            Instant at = cursorUpdatedAt;
            UUID id = cursorId;
            List<PublicArticleDto> rows = transactions.execute(
                    tx -> publicSearch.newestPage(actor.userId(), normalizedCategory, at, id, limit));
            boolean hasNext = rows.size() > limit;
            List<PublicArticleDto> items = hasNext ? rows.subList(0, limit) : rows;
            String nextCursor = null;
            if (hasNext && !items.isEmpty()) {
                PublicArticleDto last = items.getLast();
                nextCursor = CursorCodec.encode(
                        "N",
                        Long.toString(last.updatedAt().getEpochSecond()),
                        Integer.toString(last.updatedAt().getNano()),
                        last.documentId().toString());
            }
            return CursorPageResponse.of(items, limit, hasNext, nextCursor, null);
        }

        Double cursorScore = null;
        Instant cursorUpdatedAt = null;
        UUID cursorId = null;
        if (hasCursor) {
            String[] parts = CursorCodec.decode(cursor, 5);
            if (!"S".equals(parts[0])) {
                throw CursorCodec.invalidCursor();
            }
            cursorScore = CursorCodec.parseDoubleHex(parts[1]);
            cursorUpdatedAt = CursorCodec.parseInstant(parts[2], parts[3]);
            cursorId = CursorCodec.parseUuid(parts[4]);
        }
        enforcePublicSearchQuota(actor.userId());
        float[] vector = resolvePublicQueryEmbedding(normalized);
        Double score = cursorScore;
        Instant at = cursorUpdatedAt;
        UUID id = cursorId;
        List<KnowledgePublicSearchRepository.ScoredPublicArticle> rows = transactions.execute(
                tx -> publicSearch.searchPage(actor.userId(), normalized, normalizedCategory, vector,
                        score, at, id, limit, publicSearchMinVectorSimilarity));
        boolean hasNext = rows.size() > limit;
        List<KnowledgePublicSearchRepository.ScoredPublicArticle> pageRows = hasNext ? rows.subList(0, limit) : rows;
        List<PublicArticleDto> items = pageRows.stream()
                .map(KnowledgePublicSearchRepository.ScoredPublicArticle::article)
                .toList();
        String nextCursor = null;
        if (hasNext && !pageRows.isEmpty()) {
            var last = pageRows.getLast();
            PublicArticleDto doc = last.article();
            nextCursor = CursorCodec.encode(
                    "S",
                    Long.toHexString(Double.doubleToRawLongBits(last.score())),
                    Long.toString(doc.updatedAt().getEpochSecond()),
                    Integer.toString(doc.updatedAt().getNano()),
                    doc.documentId().toString());
        }
        return CursorPageResponse.of(items, limit, hasNext, nextCursor, null);
    }

    private String validatePublicSearchParams(ActorPrincipal actor, String query, String category, int limit) {
        requireEnabledActor(actor);
        String normalizedCategory = normalizedFilter(category, 100);
        if (limit < 1 || limit > 20 || (query != null
                && (query.length() > PUBLIC_SEARCH_MAX_QUERY_LENGTH || query.indexOf('\0') >= 0))) {
            throw AppException.badRequest(ErrorCode.INVALID_REQUEST,
                    "Truy vấn tối đa " + PUBLIC_SEARCH_MAX_QUERY_LENGTH + " ký tự, không chứa NUL; limit 1–20");
        }
        return normalizedCategory;
    }

    /** Clears per-actor rate-limit windows and query cache (intended for test isolation). */
    public void resetPublicSearchState() {
        synchronized (publicSearchRequests) {
            publicSearchRequests.clear();
        }
        synchronized (publicQueryCache) {
            publicQueryCache.clear();
        }
    }

    private void enforcePublicSearchQuota(UUID userId) {
        long now = System.nanoTime();
        synchronized (publicSearchRequests) {
            publicSearchRequests.values().removeIf(timestamps -> {
                while (!timestamps.isEmpty() && now - timestamps.getFirst() >= RATE_LIMIT_WINDOW_NANOS) {
                    timestamps.removeFirst();
                }
                return timestamps.isEmpty();
            });
            var timestamps = publicSearchRequests.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
            if (timestamps.size() >= publicSearchRpm) {
                throw new AppException(ErrorCode.AI_RATE_LIMITED,
                        "Bạn tìm kiếm quá nhanh. Vui lòng thử lại sau ít phút.", HttpStatus.TOO_MANY_REQUESTS);
            }
            timestamps.addLast(now);
        }
    }

    private float[] resolvePublicQueryEmbedding(String normalizedQuery) {
        String key = normalizedQuery.toLowerCase(Locale.ROOT);
        long now = System.nanoTime();
        synchronized (publicQueryCache) {
            CachedEmbedding cached = publicQueryCache.get(key);
            if (cached != null) {
                if (cached.expiresAtNanos() > now) {
                    return cached.vector();
                }
                publicQueryCache.remove(key);
            }
        }
        if (!publicSearchSlots.tryAcquire()) {
            throw new AppException(ErrorCode.AI_RATE_LIMITED,
                    "Hệ thống tìm kiếm đang bận. Vui lòng thử lại sau giây lát.", HttpStatus.TOO_MANY_REQUESTS);
        }
        try {
            float[] vector = embedQuery(normalizedQuery);
            synchronized (publicQueryCache) {
                publicQueryCache.put(key, new CachedEmbedding(vector, System.nanoTime() + EMBEDDING_CACHE_TTL_NANOS));
            }
            return vector;
        } finally {
            publicSearchSlots.release();
        }
    }

    /** Uses the same retrieval contract for the HTTP endpoint and Module AI. */
    @Transactional(propagation = Propagation.NEVER)
    public List<RetrievedChunk> searchPublished(ActorPrincipal actor, String query, int limit) {
        return search(query, actor, limit, minSimilarity);
    }

    /** Enriches internal semantic search with category/tags for staff UI without changing KnowledgeRetriever. */
    @Transactional(propagation = Propagation.NEVER)
    public List<SearchResultView> searchPublishedResults(ActorPrincipal actor, String query, int limit) {
        List<RetrievedChunk> raw = searchPublished(actor, query, limit);
        if (raw.isEmpty()) {
            return List.of();
        }
        List<UUID> docIds = raw.stream().map(RetrievedChunk::documentId).distinct().toList();
        Map<UUID, KnowledgeDocument> byId = transactions.execute(status -> {
            Map<UUID, KnowledgeDocument> map = new HashMap<>();
            for (KnowledgeDocument doc : documents.findAllById(docIds)) {
                map.put(doc.getId(), doc);
            }
            return map;
        });
        return raw.stream().map(chunk -> {
            KnowledgeDocument doc = byId.get(chunk.documentId());
            return new SearchResultView(
                    chunk.chunkId(), chunk.documentId(), chunk.documentTitle(),
                    chunk.chunkIndex(), chunk.pageNumber(), chunk.content(), chunk.similarityScore(),
                    doc != null ? doc.getCategory() : null,
                    doc != null ? List.of(doc.getTags()) : List.of());
        }).toList();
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
