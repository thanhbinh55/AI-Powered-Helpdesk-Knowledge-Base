package vn.edu.hcmus.helpdesk.knowledge.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.api.PageResponse;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorContext;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import java.util.UUID;
import java.util.List;

/** Receives authenticated uploads and metadata requests for the Knowledge module. */
@RestController
@RequestMapping("/api/v1/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {
    private final KnowledgeApplicationService service;

    /** Records a web article and its first version/job without calling an AI provider. */
    @PostMapping(value = "/articles", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<KnowledgeDocumentDto>> createArticle(HttpServletRequest request,
            @Valid @RequestBody KnowledgeArticleRequest body) {
        return ResponseEntity.accepted().body(ApiResponse.of(service.createArticle(authenticatedActor(request), body)));
    }

    /** Saves another article version and replaces any outstanding ingestion lease. */
    @PutMapping(value = "/articles/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<KnowledgeDocumentDto>> updateArticle(HttpServletRequest request, @PathVariable UUID id,
            @Valid @RequestBody KnowledgeArticleRequest body) {
        return ResponseEntity.accepted().body(ApiResponse.of(service.updateArticle(authenticatedActor(request), id, body)));
    }

    /** Returns immutable content snapshots only to staff who may read the document. */
    @GetMapping("/documents/{id}/versions")
    public ApiResponse<List<KnowledgeVersionDto>> listVersions(HttpServletRequest request, @PathVariable UUID id) {
        return ApiResponse.of(service.listVersions(authenticatedActor(request), id));
    }

    /** Acknowledges durable upload registration before any background embedding work. */
    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<KnowledgeDocumentDto>> uploadDocument(HttpServletRequest request,
            @RequestParam String title, @RequestParam MultipartFile file) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.of(service.uploadDocument(authenticatedActor(request), title, file)));
    }

    /** Reads the administrator ledger. */
    @GetMapping("/documents")
    public PageResponse<KnowledgeDocumentDto> listDocuments(HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String category, @RequestParam(required = false) String tag,
            @RequestParam(required = false) String status, @RequestParam(required = false) String q) {
        return service.listDocuments(authenticatedActor(request), page, size, category, tag, status, q);
    }

    /** Rechecks reader visibility and counts each successful detail request, including polling. */
    @GetMapping("/documents/{id}")
    public ApiResponse<KnowledgeDocumentDetailDto> getDocument(HttpServletRequest request, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int chunkPage, @RequestParam(defaultValue = "20") int chunkSize) {
        return ApiResponse.of(service.getDocumentDetail(authenticatedActor(request), id, chunkPage, chunkSize));
    }

    /** Records only the authenticated reader's own choice and returns updated totals. */
    @PostMapping(value = "/documents/{id}/feedback", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<KnowledgeVotesDto> sendFeedback(HttpServletRequest request, @PathVariable UUID id,
            @Valid @RequestBody KnowledgeFeedbackRequest body) {
        return ApiResponse.of(service.sendFeedback(authenticatedActor(request), id, body));
    }

    /** Publishes a processed document. */
    @PostMapping("/documents/{id}/publish")
    public ApiResponse<KnowledgeDocumentDto> publish(HttpServletRequest request, @PathVariable UUID id) {
        return ApiResponse.of(service.publish(authenticatedActor(request), id));
    }

    /** Archives without deleting source chunks and historical citations. */
    @PostMapping("/documents/{id}/archive")
    public ApiResponse<KnowledgeDocumentDto> archive(HttpServletRequest request, @PathVariable UUID id) {
        return ApiResponse.of(service.archive(authenticatedActor(request), id));
    }

    /** Requests another allowed attempt of a failed job. */
    @PostMapping("/documents/{id}/retry")
    public ApiResponse<KnowledgeDocumentDto> retry(HttpServletRequest request, @PathVariable UUID id) {
        return ApiResponse.of(service.retry(authenticatedActor(request), id));
    }

    /** Lists or ranks public web articles without exposing the staff-only upload corpus. */
    @GetMapping("/public-search")
    public ApiResponse<List<PublicArticleDto>> searchPublic(HttpServletRequest request,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.of(service.searchPublic(authenticatedActor(request), q, limit));
    }

    /** Searches only READY and published sources through the shared retrieval implementation. */
    @GetMapping("/search")
    public ApiResponse<List<SearchResultDto>> search(HttpServletRequest request, @RequestParam String q,
            @RequestParam(defaultValue = "10") int limit) {
        var result = service.searchPublished(authenticatedActor(request), q, limit).stream()
                .map(chunk -> new SearchResultDto(chunk.chunkId(), chunk.documentId(), chunk.documentTitle(),
                        chunk.chunkIndex(), chunk.pageNumber(), chunk.content(), chunk.similarityScore())).toList();
        return ApiResponse.of(result);
    }

    public record SearchResultDto(UUID chunkId, UUID documentId, String documentTitle,
                                  int chunkIndex, Integer pageNumber, String excerpt, double similarityScore) {}

    private ActorPrincipal authenticatedActor(HttpServletRequest request) {
        return ActorContext.get(request).orElseThrow(() ->
                AppException.unauthorized(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập"));
    }
}
