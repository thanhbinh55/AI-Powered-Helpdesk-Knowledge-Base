package vn.edu.hcmus.helpdesk.identity.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.domain.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Auth and User Profile DTOs aligned with {@code frontend/src/types/api.ts}.
 */
public final class AuthDtos {

    private AuthDtos() {}

    public record EmailRequestAccepted(long retryAfterSeconds) {}

    public record StartRegistration(
            @NotBlank(message = "Họ và tên không được để trống")
            @Size(min = 2, max = 120, message = "Họ và tên phải từ 2 đến 120 ký tự") String fullName,
            @NotBlank(message = "Email không được để trống")
            @Email(message = "Email không đúng định dạng")
            @Size(max = 255, message = "Email tối đa 255 ký tự") String email
    ) {}

    public record EmailRequest(
            @NotBlank(message = "Email không được để trống")
            @Email(message = "Email không đúng định dạng")
            @Size(max = 255, message = "Email tối đa 255 ký tự") String email
    ) {}

    public record CompleteEmailAction(
            @NotBlank @Size(min = 43, max = 43) String token,
            @NotBlank(message = "Mật khẩu không được để trống")
            @Size(max = 100, message = "Mật khẩu vượt giới hạn độ dài") String password,
            @NotBlank(message = "Xác nhận mật khẩu không được để trống")
            @Size(max = 100, message = "Xác nhận mật khẩu vượt giới hạn độ dài") String confirmPassword
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email không được để trống")
            @Email(message = "Email không đúng định dạng")
            String email,

            @NotBlank(message = "Mật khẩu không được để trống")
            @Size(max = 256, message = "Mật khẩu vượt giới hạn độ dài")
            String password
    ) {}

    public record UserProfileDto(
            UUID id,
            String email,
            String fullName,
            UserRole role,
            boolean enabled,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static UserProfileDto from(User user) {
            return new UserProfileDto(
                    user.getId(),
                    user.getEmail(),
                    user.getFullName(),
                    user.getRole(),
                    user.isEnabled(),
                    user.getCreatedAt(),
                    user.getUpdatedAt()
            );
        }
    }

    public record AuthTokenResponse(
            String accessToken,
            long expiresInSeconds,
            UserProfileDto user
    ) {}
}
