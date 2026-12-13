package vn.edu.hcmus.helpdesk.ticket.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.hcmus.helpdesk.common.api.*;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.ticket.application.*;
import vn.edu.hcmus.helpdesk.ticket.domain.*;
import vn.edu.hcmus.helpdesk.ticket.infrastructure.TicketMessageRepository.MessageView;
import vn.edu.hcmus.helpdesk.ticket.infrastructure.TicketEventRepository.StatusChange;

@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {
    private final TicketApplicationService service;
    private final TicketSummaryService summaries;

    record Create(@NotBlank @Size(min = 5, max = 150) String subject,
                  @NotBlank @Size(min = 10, max = 5000) String description) {}
    record Claim(@NotNull @PositiveOrZero Long version, @Size(max = 128) String claimReceipt) {}
    record Assignment(@NotNull UUID assignedAgentId, @NotNull @PositiveOrZero Long version) {}
    record PriorityChange(@NotNull @Pattern(regexp = "LOW|NORMAL|HIGH") String priority,
                          @NotNull @PositiveOrZero Long version) {}
    enum Action {
        REQUEST_INFO(TicketAction.WAIT_CUSTOMER), RESOLVE(TicketAction.RESOLVE),
        REOPEN(TicketAction.REOPEN), CLOSE(TicketAction.CLOSE);

        final TicketAction domainAction;
        Action(TicketAction domainAction) { this.domainAction = domainAction; }
    }
    record Transition(@NotNull Action action, @NotNull @PositiveOrZero Long version, @Size(max = 5000) String question) {}

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<TicketDto> createTicket(@CurrentActor ActorPrincipal actor, @Valid @RequestBody Create request) {
        return ApiResponse.of(service.createTicket(actor, request.subject(), request.description()));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<TicketDto> createWithAttachment(@CurrentActor ActorPrincipal actor, @Valid @ModelAttribute Create request,
                                               @RequestParam("file") List<MultipartFile> files) {
        if (files.size() != 1) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Chỉ được đính kèm một tệp.");
        }
        return ApiResponse.of(service.createTicket(actor, request.subject(), request.description(), files.getFirst()));
    }

    @GetMapping("/{id}/attachment")
    ResponseEntity<byte[]> downloadAttachment(@CurrentActor ActorPrincipal actor, @PathVariable UUID id) {
        var file = service.downloadAttachment(actor, id);
        var disposition = ContentDisposition.attachment().filename(file.getFilename(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .cacheControl(CacheControl.noStore()).body(file.getContent());
    }

    @GetMapping
    PageResponse<TicketDto> listTickets(@CurrentActor ActorPrincipal actor, @ModelAttribute TicketListQuery filters,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.listTickets(actor, filters, page, size);
    }

    @GetMapping("/cursor")
    CursorPageResponse<TicketDto> listTicketsByCursor(
            @CurrentActor ActorPrincipal actor,
            @ModelAttribute TicketListQuery filters,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "12") int size) {
        return service.listTicketsByCursor(actor, filters, cursor, size);
    }

    @GetMapping("/{id}")
    ApiResponse<TicketDto> getTicket(@CurrentActor ActorPrincipal actor, @PathVariable UUID id) {
        return ApiResponse.of(service.getTicket(actor, id));
    }

    @PostMapping("/{id}/ai-summary")
    ApiResponse<TicketSummaryDto> summarizeTicket(@CurrentActor ActorPrincipal actor, @PathVariable UUID id) {
        return ApiResponse.of(summaries.summarize(actor, id));
    }

    @PostMapping("/{id}/claim")
    ApiResponse<TicketDto> claimTicket(@CurrentActor ActorPrincipal actor, @PathVariable UUID id,
                                       @Valid @RequestBody Claim request) {
        return ApiResponse.of(service.claimTicket(actor, id, request.version(), request.claimReceipt()));
    }

    @PatchMapping("/{id}/assignment")
    ApiResponse<TicketDto> assignTicket(@CurrentActor ActorPrincipal actor, @PathVariable UUID id,
                                        @Valid @RequestBody Assignment request) {
        return ApiResponse.of(service.assignTicket(actor, id, request.assignedAgentId(), request.version()));
    }

    @PatchMapping("/{id}/priority")
    ApiResponse<TicketDto> updatePriority(@CurrentActor ActorPrincipal actor, @PathVariable UUID id,
                                          @Valid @RequestBody PriorityChange request) {
        return ApiResponse.of(service.updatePriority(actor, id, TicketPriority.valueOf(request.priority()), request.version()));
    }

    @PostMapping("/{id}/transitions")
    ApiResponse<TicketDto> transitionTicket(@CurrentActor ActorPrincipal actor, @PathVariable UUID id,
                                            @Valid @RequestBody Transition request) {
        return ApiResponse.of(service.transitionTicket(actor, id, request.action().domainAction, request.version(), request.question()));
    }

    @GetMapping("/{id}/messages")
    ApiResponse<List<MessageView>> listMessages(@CurrentActor ActorPrincipal actor, @PathVariable UUID id) {
        return ApiResponse.of(service.listMessages(actor, id));
    }

    @GetMapping("/{id}/events")
    ApiResponse<List<TicketEventDto>> listEvents(@CurrentActor ActorPrincipal actor, @PathVariable UUID id) {
        return ApiResponse.of(service.listEvents(actor, id));
    }

    @GetMapping("/{id}/status-changes")
    ApiResponse<List<StatusChange>> customerStatusChanges(@CurrentActor ActorPrincipal actor, @PathVariable UUID id) {
        return ApiResponse.of(service.customerStatusChanges(actor, id));
    }
}
