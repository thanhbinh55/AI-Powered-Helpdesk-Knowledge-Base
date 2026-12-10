package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.knowledge.domain.*;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.embedding.BatchEmbeddingCapable;
import vn.edu.hcmus.helpdesk.knowledge.port.*;
import vn.edu.hcmus.helpdesk.knowledge.port.DocumentParserPort.ParsedPage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Processes one leased job at a time with separate claim, computation and completion boundaries. */
@Component
public class KnowledgeIngestionWorker implements AutoCloseable {
    record Claim(UUID jobId, UUID documentId, UUID token, String storageKey, String mimeType,
                 KnowledgeSourceType sourceType, int documentVersion, String markdownContent) {}
    record EmbeddedPage(ParsedPage page, float[] vector) {}

    private final KnowledgeIngestionJobRepository jobs;
    private final KnowledgeDocumentRepository documents;
    private final KnowledgeChunkRepository chunks;
    private final FileStoragePort storage;
    private final PdfBoxDocumentParser pdfParser;
    private final PlainTextMarkdownParser textParser;
    private final KnowledgeChunker chunker;
    private final EmbeddingProvider embedding;
    private final TransactionTemplate transactions;
    private final Duration leaseTtl;
    private final Duration jobTimeout;
    private final ThreadPoolExecutor computation;
    private final AtomicBoolean polling = new AtomicBoolean(false);

    public KnowledgeIngestionWorker(KnowledgeIngestionJobRepository jobs, KnowledgeDocumentRepository documents,
            KnowledgeChunkRepository chunks, FileStoragePort storage, PdfBoxDocumentParser pdfParser,
            PlainTextMarkdownParser textParser, KnowledgeChunker chunker, EmbeddingProvider embedding,
            PlatformTransactionManager manager,
            @Value("${app.knowledge.ingestion.lease-ttl:PT120S}") Duration leaseTtl,
            @Value("${app.knowledge.ingestion.job-timeout:PT60S}") Duration jobTimeout) {
        if (jobTimeout.isNegative() || jobTimeout.isZero() || leaseTtl.compareTo(jobTimeout.plusSeconds(20)) <= 0) {
            throw new IllegalArgumentException("Ingestion lease must exceed the positive job timeout by more than 20 seconds");
        }
        this.jobs = jobs;
        this.documents = documents;
        this.chunks = chunks;
        this.storage = storage;
        this.pdfParser = pdfParser;
        this.textParser = textParser;
        this.chunker = chunker;
        this.embedding = embedding;
        this.leaseTtl = leaseTtl;
        this.jobTimeout = jobTimeout;
        transactions = new TransactionTemplate(manager);
        transactions.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRES_NEW);
        transactions.setTimeout(10);
        computation = new ThreadPoolExecutor(1, 3, 30, TimeUnit.SECONDS, new SynchronousQueue<>(), task -> {
            Thread thread = new Thread(task, "knowledge-ingestion");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Polls without a surrounding transaction and applies only results belonging to the current lease. */
    @Scheduled(initialDelayString = "${app.knowledge.ingestion.poll-delay-ms:5000}",
            fixedDelayString = "${app.knowledge.ingestion.poll-delay-ms:5000}")
    @Transactional(propagation = Propagation.NEVER)
    public void pollAndProcessNextJob() {
        if (!polling.compareAndSet(false, true)) return;
        try {
            Claim claim = claimNext();
            if (claim == null) return;
            FutureTask<List<EmbeddedPage>> future = new FutureTask<>(() -> compute(claim));
            try {
                computation.execute(future);
                complete(claim, future.get(jobTimeout.toMillis(), TimeUnit.MILLISECONDS));
            } catch (RejectedExecutionException exception) {
                fail(claim, "INGESTION_ERROR", false);
            } catch (TimeoutException exception) {
                future.cancel(true);
                fail(claim, "AI_PROVIDER_TIMEOUT", false);
            } catch (InterruptedException exception) {
                future.cancel(true);
                fail(claim, "INGESTION_INTERRUPTED", false);
                Thread.currentThread().interrupt();
            } catch (ExecutionException exception) {
                Throwable cause = exception.getCause();
                if (cause instanceof KnowledgeIngestionException ingestion) {
                    fail(claim, ingestion.code(), ingestion.permanent());
                } else if (cause instanceof AppException provider) {
                    fail(claim, provider.getErrorCode().name(), false);
                } else {
                    fail(claim, "INGESTION_ERROR", false);
                }
            } catch (RuntimeException exception) {
                fail(claim, "INGESTION_ERROR", false);
            }
        } finally {
            polling.set(false);
        }
    }

    /** Locks jobs before documents, then commits ownership before any file or provider work. */
    Claim claimNext() {
        return transactions.execute(transaction -> {
            var job = jobs.lockNextDue().orElse(null);
            if (job == null) return null;
            var document = documents.lockById(job.getDocumentId()).orElseThrow();
            Instant now = Instant.now();
            if (document.getStatus() == DocumentStatus.ARCHIVED) {
                job.handleFailure("DOCUMENT_ARCHIVED", true, now);
                return null;
            }
            if (document.getStatus() == DocumentStatus.READY) {
                job.handleFailure("DOCUMENT_NOT_PROCESSABLE", true, now);
                return null;
            }
            if (job.getAttempts() >= Math.min(job.getMaxAttempts(), 3)) {
                job.handleFailure("INGESTION_ATTEMPTS_EXHAUSTED", true, now);
                document.markFailed("INGESTION_ATTEMPTS_EXHAUSTED", now);
                return null;
            }
            UUID token = UUID.randomUUID();
            job.claimWithLease(token, now, leaseTtl);
            document.markProcessing();
            return new Claim(job.getId(), document.getId(), token, document.getStorageKey(), document.getMimeType(),
                    document.getSourceType(), document.getCurrentVersion(), document.getMarkdownContent());
        });
    }

    /** Performs bounded parsing and embedding outside DB transactions. */
    private List<EmbeddedPage> compute(Claim claim) throws Exception {
        DocumentParserPort parser = switch (claim.mimeType()) {
            case "application/pdf" -> pdfParser;
            case "text/plain", "text/markdown" -> textParser;
            default -> throw new KnowledgeIngestionException("UNSUPPORTED_FILE_TYPE", true);
        };
        List<ParsedPage> pages;
        try (var input = claim.sourceType() == KnowledgeSourceType.WEB_EDITOR
                ? new ByteArrayInputStream(claim.markdownContent().getBytes(StandardCharsets.UTF_8))
                : storage.read(claim.storageKey())) {
            pages = chunker.split(parser.parse(input, claim.mimeType()));
        }
        List<EmbeddedPage> result = new ArrayList<>(pages.size());
        if (embedding instanceof BatchEmbeddingCapable batch && pages.size() > 1) {
            List<String> contents = pages.stream().map(ParsedPage::content).toList();
            List<EmbeddingResult> embeddings = batch.embedBatch(contents);
            if (embeddings == null || embeddings.size() != pages.size()) {
                throw new KnowledgeIngestionException("AI_PROVIDER_ERROR", false);
            }
            String model = null;
            for (int i = 0; i < pages.size(); i++) {
                EmbeddingResult value = embeddings.get(i);
                validateEmbedding(value);
                if (model != null && !model.equals(value.model())) {
                    throw new KnowledgeIngestionException("AI_PROVIDER_ERROR", false);
                }
                model = value.model();
                result.add(new EmbeddedPage(pages.get(i), value.vector().clone()));
            }
            return result;
        }
        String model = null;
        for (ParsedPage page : pages) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            EmbeddingResult value = embedding.embed(page.content());
            validateEmbedding(value);
            if (model != null && !model.equals(value.model())) throw new KnowledgeIngestionException("AI_PROVIDER_ERROR", false);
            model = value.model();
            result.add(new EmbeddedPage(page, value.vector().clone()));
        }
        return result;
    }

    /** Appends versioned chunks only for the current lease and source revision, then marks READY/COMPLETED. */
    void complete(Claim claim, List<EmbeddedPage> result) {
        transactions.executeWithoutResult(transaction -> {
            var job = jobs.lockById(claim.jobId()).orElseThrow();
            var document = documents.lockById(claim.documentId()).orElseThrow();
            Instant now = Instant.now();
            if (!job.ownsLease(claim.token(), now) || document.getStatus() != DocumentStatus.PROCESSING
                    || document.getCurrentVersion() != claim.documentVersion()) return;
            int firstIndex = Math.addExact(chunks.findLastIndex(document.getId()), 1);
            for (int index = 0; index < result.size(); index++) {
                var section = result.get(index);
                chunks.save(KnowledgeChunk.create(document.getId(), Math.addExact(firstIndex, index),
                        claim.documentVersion(), section.page().pageNumber(), section.page().content(), section.vector(), now));
            }
            document.markReady(now);
            job.markCompleted(now);
        });
    }

    /** Applies failures only while this worker owns the live lease for the current source revision. */
    void fail(Claim claim, String code, boolean permanent) {
        transactions.executeWithoutResult(transaction -> {
            var job = jobs.lockById(claim.jobId()).orElseThrow();
            var document = documents.lockById(claim.documentId()).orElseThrow();
            Instant now = Instant.now();
            if (!job.ownsLease(claim.token(), now) || document.getCurrentVersion() != claim.documentVersion()) return;
            job.handleFailure(code, permanent, now);
            if (document.getStatus() == DocumentStatus.ARCHIVED) return;
            if (job.getStatus() == KnowledgeIngestionJobStatus.FAILED) document.markFailed(code, now);
        });
    }

    private void validateEmbedding(EmbeddingResult result) {
        if (result == null || !result.isValid()) throw new KnowledgeIngestionException("AI_PROVIDER_ERROR", false);
    }

    /** Interrupts pending provider work when the application shuts down. */
    @PreDestroy
    @Override
    public void close() {
        computation.shutdownNow();
    }
}
