package vn.edu.hcmus.helpdesk.identity.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.domain.User;

import java.time.Instant;
import java.util.UUID;

/**
 * User Profile and Admin Agent Management DTOs aligned with {@code frontend/src/types/api.ts}.
 */
public final class UserDtos {

    private UserDtos() {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Họ và tên không được để trống")
            @Size(min = 2, max = 120, message = "Họ và tên phải từ 2 đến 120 ký tự")
            String fullName
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Mật khẩu hiện tại không được để trống")
            String currentPassword,

            @NotBlank(message = "Mật khẩu mới không được để trống")
            @Size(min = 8, max = 100, message = "Mật khẩu mới phải từ 8 đến 100 ký tự")
            String newPassword,

            @NotBlank(message = "Xác nhận mật khẩu mới không được để trống")
            String confirmPassword
    ) {}

    public enum AgentStatusFilter {
        ACTIVE,
        INACTIVE,
        ALL
    }

    public record CreateAgentRequest(
            @NotBlank(message = "Họ và tên không được để trống")
            @Size(min = 2, max = 120, message = "Họ và tên phải từ 2 đến 120 ký tự")
            String fullName,

            @NotBlank(message = "Email không được để trống")
            @Email(message = "Email không đúng định dạng")
            @Size(max = 255)
            String email,

            @NotBlank(message = "Mật khẩu không được để trống")
            @Size(min = 8, max = 100, message = "Mật khẩu phải từ 8 đến 100 ký tự")
            @Pattern(
                    regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,100}$",
                    message = "Mật khẩu phải có ít nhất 8 ký tự, gồm cả chữ cái và chữ số"
            )
            String password
    ) {}

    public record SetAgentEnabledRequest(
            @NotNull(message = "Trạng thái kích hoạt không được để trống")
            Boolean enabled
    ) {}

    public record AgentSummaryDto(
            UUID id,
            String email,
            String fullName,
            UserRole role,
            boolean enabled,
            boolean locked,
            Instant lockedUntil,
            Instant createdAt,
            Instant updatedAt,
            long openTicketCount
    ) {
        public static AgentSummaryDto from(User agent) {
            return from(agent, 0L);
        }

        public static AgentSummaryDto from(User agent, long openTicketCount) {
            boolean isLocked = agent.isLocked(Instant.now());
            return new AgentSummaryDto(
                    agent.getId(),
                    agent.getEmail(),
                    agent.getFullName(),
                    agent.getRole(),
                    agent.isEnabled(),
                    isLocked,
                    isLocked ? agent.getLockedUntil() : null,
                    agent.getCreatedAt(),
                    agent.getUpdatedAt(),
                    openTicketCount
            );
        }
    }
}
