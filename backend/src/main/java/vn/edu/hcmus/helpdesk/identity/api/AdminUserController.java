package vn.edu.hcmus.helpdesk.identity.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.CurrentActor;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.UserProfileDto;
import vn.edu.hcmus.helpdesk.identity.application.UserApplicationService;

import java.util.UUID;

/**
 * Admin User Account Controls ({@code /api/v1/admin/users/*}) — manual unlock after lockout (SCRUM-68).
 */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserApplicationService userApplicationService;

    @PostMapping("/{id}/unlock")
    public ResponseEntity<ApiResponse<UserProfileDto>> unlockUser(
            @CurrentActor ActorPrincipal actor,
            @PathVariable UUID id
    ) {
        if (!actor.isAdmin()) {
            throw AppException.forbidden(
                    ErrorCode.FORBIDDEN,
                    "Chỉ Quản trị viên mới có quyền mở khóa tài khoản"
            );
        }
        return ResponseEntity.ok(ApiResponse.of(userApplicationService.unlockUser(id)));
    }
}
