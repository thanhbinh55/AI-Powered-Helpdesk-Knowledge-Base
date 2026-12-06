package vn.edu.hcmus.helpdesk.identity.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.CurrentActor;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.UserProfileDto;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.ChangePasswordRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.UpdateProfileRequest;
import vn.edu.hcmus.helpdesk.identity.application.UserApplicationService;

/**
 * Self-service User Profile REST Controller ({@code /api/v1/users/*}).
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserApplicationService userApplicationService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileDto>> getMyProfile(@CurrentActor ActorPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.of(userApplicationService.getProfile(actor.userId())));
    }

    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileDto>> updateMyProfile(
            @CurrentActor ActorPrincipal actor,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(userApplicationService.updateProfile(actor.userId(), request)));
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changeMyPassword(
            @CurrentActor ActorPrincipal actor,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userApplicationService.changePassword(actor.userId(), request);
        return ResponseEntity.noContent().build();
    }
}
