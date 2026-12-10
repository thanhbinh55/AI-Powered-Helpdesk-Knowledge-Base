package vn.edu.hcmus.helpdesk.ai.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmus.helpdesk.ai.application.AISuggestionApplicationService;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionDto;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.CurrentActor;

import java.util.List;
import java.util.UUID;

/** Apply (POST /tickets/{id}/messages) and discard routes live in WorkflowController (Template 2 Figure 3.3a). */
@RestController
@RequestMapping("/api/v1/tickets/{ticketId}/ai-suggestions")
@RequiredArgsConstructor
public class AISuggestionController {
    private final AISuggestionApplicationService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AISuggestionDto> generate(@PathVariable UUID ticketId, @CurrentActor ActorPrincipal actor) {
        return ApiResponse.of(service.generateSuggestion(actor, ticketId));
    }

    @GetMapping
    public ApiResponse<List<AISuggestionDto>> history(@PathVariable UUID ticketId, @CurrentActor ActorPrincipal actor) {
        return ApiResponse.of(service.listHistory(actor, ticketId));
    }

    @GetMapping("/{suggestionId}/sources/{chunkId}/origin")
    public ApiResponse<String> citationOrigin(
            @PathVariable UUID ticketId, @PathVariable UUID suggestionId, @PathVariable UUID chunkId,
            @CurrentActor ActorPrincipal actor) {
        return ApiResponse.of(service.findCitationOrigin(actor, ticketId, suggestionId, chunkId));
    }
}
