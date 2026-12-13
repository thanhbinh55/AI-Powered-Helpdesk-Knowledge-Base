package vn.edu.hcmus.helpdesk.identity.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.api.PageResponse;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.CurrentActor;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.AgentStatusFilter;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.AgentSummaryDto;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.CreateAgentRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.SetAgentEnabledRequest;
import vn.edu.hcmus.helpdesk.identity.application.UserApplicationService;

import java.util.UUID;

/**
 * Admin Support Agent Management REST Controller ({@code /api/v1/admin/agents/*}).
 */
@RestController
@RequestMapping("/api/v1/admin/agents")
@RequiredArgsConstructor
public class AdminAgentController {

    private final UserApplicationService userApplicationService;

    @GetMapping
    public ResponseEntity<PageResponse<AgentSummaryDto>> listAgents(
            @CurrentActor ActorPrincipal actor,
            @RequestParam(defaultValue = "ALL") AgentStatusFilter status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        requireAdmin(actor);
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.ASC, "id"))
        );
        return ResponseEntity.ok(userApplicationService.listAgents(status, q, pageable));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AgentSummaryDto>> createAgent(
            @CurrentActor ActorPrincipal actor,
            @Valid @RequestBody CreateAgentRequest request
    ) {
        requireAdmin(actor);
        AgentSummaryDto created = userApplicationService.createAgent(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(created));
    }

    @PatchMapping("/{id}/enabled")
    public ResponseEntity<ApiResponse<AgentSummaryDto>> toggleAgentEnabled(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id,
            @Valid @RequestBody SetAgentEnabledRequest request
    ) {
        requireAdmin(actor);
        return ResponseEntity.ok(ApiResponse.of(userApplicationService.setAgentEnabled(id, request.enabled())));
    }

    private void requireAdmin(ActorPrincipal actor) {
        if (!actor.isAdmin()) {
            throw AppException.forbidden(
                    ErrorCode.FORBIDDEN,
                    "Chỉ Quản trị viên mới có quyền thực hiện thao tác này"
            );
        }
    }
}
