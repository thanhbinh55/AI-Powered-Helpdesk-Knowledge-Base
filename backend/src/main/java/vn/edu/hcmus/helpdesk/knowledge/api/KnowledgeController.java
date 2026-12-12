package vn.edu.hcmus.helpdesk.knowledge.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.api.CursorPageResponse;
import vn.edu.hcmus.helpdesk.common.api.PageResponse;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.CurrentActor;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;

import java.util.List;
import java.util.UUID;

/** Receives authenticated uploads and metadata requests for the Knowledge module. */
@RestController
@RequestMapping("/api/v1/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {
    private final KnowledgeApplicationService service;

    /** Records a web article and its first version/job without calling an AI provider. */
    @PostMapping(value = "/articles", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<KnowledgeDocumentDto>> createArticle(
            @CurrentActor ActorPrincipal actor,
            @Valid @RequestBody KnowledgeArticleRequest body) {
        return ResponseEntity.accepted().body(ApiResponse.of(service.createArticle(actor, body)));
    }

    /** Saves another article version and replaces any outstanding ingestion lease. */
    @PutMapping(value = "/articles/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<KnowledgeDocumentDto>> updateArticle(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id,
            @Valid @RequestBody KnowledgeArticleRequest body) {
        return ResponseEntity.accepted().body(ApiResponse.of(service.updateArticle(actor, id, body)));
    }

    /** Returns immutable content snapshots only to staff who may read the document. */
    @GetMapping("/documents/{id}/versions")
    public ApiResponse<List<KnowledgeVersionDto>> listVersions(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id) {
        return ApiResponse.of(service.listVersions(actor, id));
    }

    /** Acknowledges durable upload registration before any background embedding work. */
    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<KnowledgeDocumentDto>> uploadDocument(
            @CurrentActor ActorPrincipal actor,
            @RequestParam String title,
            @RequestParam MultipartFile file) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.of(service.uploadDocument(actor, title, file)));
    }

    /** Reads the administrator document ledger. */
    @GetMapping("/documents")
    public PageResponse<KnowledgeDocumentDto> listDocuments(
            @CurrentActor ActorPrincipal actor,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q) {
        return service.listDocuments(actor, page, size, category, tag, status, q);
    }

    /** Returns role-filtered document details and increments view count only on published reads. */
    @GetMapping("/documents/{id}")
    public ApiResponse<KnowledgeDocumentDetailView> getDocument(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int chunkPage,
            @RequestParam(defaultValue = "20") int chunkSize) {
        return ApiResponse.of(service.getDocumentDetailView(actor, id, chunkPage, chunkSize));
    }

    /** Records only the authenticated reader's own choice and returns updated totals. */
    @PostMapping(value = "/documents/{id}/feedback", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<KnowledgeVotesDto> sendFeedback(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id,
            @Valid @RequestBody KnowledgeFeedbackRequest body) {
        return ApiResponse.of(service.sendFeedback(actor, id, body));
    }

    @DeleteMapping("/documents/{id}/feedback")
    public ApiResponse<KnowledgeVotesDto> removeFeedback(
            @CurrentActor ActorPrincipal actor, @PathVariable UUID id) {
        return ApiResponse.of(service.removeFeedback(actor, id));
    }

    /** Publishes a processed document. */
    @PostMapping("/documents/{id}/publish")
    public ApiResponse<KnowledgeDocumentDto> publish(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id) {
        return ApiResponse.of(service.publish(actor, id));
    }

    /** Archives without deleting source chunks and historical citations. */
    @PostMapping("/documents/{id}/archive")
    public ApiResponse<KnowledgeDocumentDto> archive(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id) {
        return ApiResponse.of(service.archive(actor, id));
    }

    /** Requests another allowed attempt of a failed job. */
    @PostMapping("/documents/{id}/retry")
    public ApiResponse<KnowledgeDocumentDto> retry(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id) {
        return ApiResponse.of(service.retry(actor, id));
    }

    /** Lists or ranks public web articles without exposing the staff-only upload corpus. */
    @GetMapping("/public-search")
    public ApiResponse<List<PublicArticleDto>> searchPublic(
            @CurrentActor ActorPrincipal actor,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.of(service.searchPublic(actor, q, category, limit));
    }

    /** Cursor-paginated variant of public web articles for infinite scroll in Hỏi đáp. */
    @GetMapping("/public-search/cursor")
    public CursorPageResponse<PublicArticleDto> searchPublicCursor(
            @CurrentActor ActorPrincipal actor,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "10") int limit) {
        return service.searchPublicCursor(actor, q, category, cursor, limit);
    }

    /** Searches only READY and published sources through the shared retrieval implementation. */
    @GetMapping("/search")
    public ApiResponse<List<SearchResultDto>> search(
            @CurrentActor ActorPrincipal actor,
            @RequestParam String q,
            @RequestParam(defaultValue = "10") int limit) {
        var result = service.searchPublishedResults(actor, q, limit).stream()
                .map(item -> new SearchResultDto(item.chunkId(), item.documentId(), item.documentTitle(),
                        item.chunkIndex(), item.pageNumber(), item.excerpt(), item.similarityScore(),
                        item.category(), item.tags()))
                .toList();
        return ApiResponse.of(result);
    }

    public record SearchResultDto(UUID chunkId, UUID documentId, String documentTitle,
                                  int chunkIndex, Integer pageNumber, String excerpt, double similarityScore,
                                  String category, List<String> tags) {}
}
