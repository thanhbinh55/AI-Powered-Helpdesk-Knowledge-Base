package vn.edu.hcmus.helpdesk.workflow.api;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionDto;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.error.*;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.ticket.application.TicketApplicationService;
import vn.edu.hcmus.helpdesk.ticket.domain.MessageVisibility;
import vn.edu.hcmus.helpdesk.ticket.port.TicketMessageDto;
import vn.edu.hcmus.helpdesk.workflow.application.ApplySuggestionWorkflowService;

@RestController
@RequiredArgsConstructor
public class WorkflowController {
    private final TicketApplicationService tickets;
    private final ApplySuggestionWorkflowService workflow;

    record CreateMessage(@NotBlank @Size(max = 5000) String body, @NotNull MessageVisibility visibility,
                         UUID suggestionId) {}
    record PostedMessage(@JsonUnwrapped TicketMessageDto message, UserRole authorRole) {}

    @PostMapping("/api/v1/tickets/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<PostedMessage> postMessage(@CurrentActor ActorPrincipal actor, @PathVariable UUID id,
                                           @Valid @RequestBody CreateMessage request) {
        TicketMessageDto message;
        if (request.suggestionId() == null) {
            message = tickets.addMessage(actor, id, request.body(), request.visibility());
        } else {
            if (request.visibility() != MessageVisibility.PUBLIC) {
                throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Gợi ý chỉ dùng cho phản hồi công khai.");
            }
            message = workflow.sendPublicReplyFromSuggestion(actor, id, request.suggestionId(), request.body());
        }
        return ApiResponse.of(new PostedMessage(message, actor.role()));
    }

    @PostMapping("/api/v1/ai-suggestions/{id}/discard")
    ApiResponse<AISuggestionDto> discard(@CurrentActor ActorPrincipal actor, @PathVariable UUID id) {
        return ApiResponse.of(workflow.discardSuggestion(actor, id));
    }
}
