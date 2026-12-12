package vn.edu.hcmus.helpdesk.identity.application;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmus.helpdesk.common.api.PageResponse;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.UserProfileDto;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.AgentStatusFilter;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.AgentSummaryDto;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.ChangePasswordRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.CreateAgentRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.UpdateProfileRequest;
import vn.edu.hcmus.helpdesk.identity.domain.User;
import vn.edu.hcmus.helpdesk.identity.infrastructure.AuthSessionRepository;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Handles user profile management, admin agent management, and {@link UserPrincipalPort}
 * active-actor resolution (UC-03, UC-04, BR-16).
 */
@Service
@RequiredArgsConstructor
public class UserApplicationService implements UserPrincipalPort {

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;

    @Override
    @Transactional(readOnly = true)
    public ActorPrincipal loadActiveActor(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AppException.unauthorized(
                        ErrorCode.UNAUTHORIZED,
                        "Tài khoản không còn tồn tại"
                ));

        return activeActor(user);
    }

    @Override
    @Transactional(readOnly = true)
    public ActorPrincipal loadTokenActor(UUID userId, long credentialVersion) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AppException.unauthorized(ErrorCode.UNAUTHORIZED, "Phiên đã hết hiệu lực"));
        if (user.getCredentialVersion() != credentialVersion) {
            throw AppException.unauthorized(ErrorCode.TOKEN_EXPIRED, "Phiên đã hết hiệu lực");
        }
        return activeActor(user);
    }

    private ActorPrincipal activeActor(User user) {
        if (!user.isEnabled()) {
            throw AppException.forbidden(
                    ErrorCode.ACCOUNT_DISABLED,
                    "Tài khoản đã bị vô hiệu hóa"
            );
        }

        return new ActorPrincipal(user.getId(), user.getEmail(), user.getRole(), user.isEnabled());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AgentCandidate> findLeastLoadedEnabledAgent() {
        List<Object[]> rows = userRepository.findLeastLoadedEnabledAgent();
        if (rows == null || rows.isEmpty()) {
            return Optional.empty();
        }
        Object[] row = rows.get(0);
        UUID id = row[0] instanceof UUID uuid ? uuid : UUID.fromString(row[0].toString());
        String fullName = row[1] != null ? row[1].toString() : "";
        long openCount = row[2] instanceof Number num ? num.longValue() : 0L;
        return Optional.of(new AgentCandidate(id, fullName, openCount));
    }

    @Transactional
    public UserProfileDto unlockUser(UUID userId) {
        User user = findUserOrThrow(userId);
        user.resetLoginLockout(Instant.now());
        return UserProfileDto.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(UUID userId) {
        User user = findUserOrThrow(userId);
        return UserProfileDto.from(user);
    }

    @Transactional
    public UserProfileDto updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = findUserOrThrow(userId);
        user.updateProfile(request.fullName(), Instant.now());
        return UserProfileDto.from(user);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new AppException(
                    ErrorCode.VALIDATION_FAILED,
                    "Mật khẩu mới và xác nhận mật khẩu không khớp",
                    HttpStatus.BAD_REQUEST,
                    Map.of("confirmPassword", "Xác nhận mật khẩu không khớp")
            );
        }

        User user = userRepository.findByIdForUpdate(userId).orElseThrow(() -> AppException.notFound("Không tìm thấy tài khoản người dùng"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new AppException(
                    ErrorCode.INVALID_CREDENTIALS,
                    "Mật khẩu hiện tại không chính xác",
                    HttpStatus.BAD_REQUEST,
                    Map.of("currentPassword", "Mật khẩu hiện tại không chính xác")
            );
        }

        Instant now = Instant.now();
        passwordPolicy.validate("newPassword", request.newPassword());
        user.changePasswordHash(passwordEncoder.encode(request.newPassword()), now);
        authSessionRepository.revokeAllActiveByUserId(userId, now);
    }

    @Transactional(readOnly = true)
    public PageResponse<AgentSummaryDto> listAgents(AgentStatusFilter status, Pageable pageable) {
        return listAgents(status, null, pageable);
    }

    @Transactional(readOnly = true)
    public PageResponse<AgentSummaryDto> listAgents(AgentStatusFilter status, String query, Pageable pageable) {
        Page<User> page;
        if (query != null && !query.isBlank()) {
            String trimmed = query.strip();
            if (trimmed.length() > 200 || trimmed.indexOf('\0') >= 0) {
                throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Từ khóa tìm kiếm nhân viên không hợp lệ.");
            }
            String escaped = trimmed.toLowerCase(Locale.ROOT)
                    .replace("!", "!!")
                    .replace("%", "!%")
                    .replace("_", "!_");
            String pattern = "%" + escaped + "%";
            Boolean enabledFilter = switch (status) {
                case ACTIVE -> Boolean.TRUE;
                case INACTIVE -> Boolean.FALSE;
                case ALL -> null;
            };
            page = userRepository.searchAgents(UserRole.AGENT, enabledFilter, pattern, pageable);
        } else {
            page = switch (status) {
                case ACTIVE -> userRepository.findByRoleAndEnabled(UserRole.AGENT, true, pageable);
                case INACTIVE -> userRepository.findByRoleAndEnabled(UserRole.AGENT, false, pageable);
                case ALL -> userRepository.findByRole(UserRole.AGENT, pageable);
            };
        }
        Map<UUID, Long> openCounts = loadOpenTicketCounts(page.getContent().stream().map(User::getId).toList());
        return PageResponse.from(page.map(agent ->
                AgentSummaryDto.from(agent, openCounts.getOrDefault(agent.getId(), 0L))));
    }

    @Transactional
    public AgentSummaryDto createAgent(CreateAgentRequest request) {
        String normalizedEmail = User.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw AppException.conflict(
                    ErrorCode.EMAIL_ALREADY_EXISTS,
                    "Địa chỉ email này đã được sử dụng"
            );
        }

        passwordPolicy.validate("password", request.password());
        String passwordHash = passwordEncoder.encode(request.password());
        User agent = User.createAgent(normalizedEmail, passwordHash, request.fullName(), Instant.now());
        return AgentSummaryDto.from(userRepository.save(agent));
    }

    @Transactional
    public AgentSummaryDto setAgentEnabled(UUID agentId, boolean enabled) {
        User agent = userRepository.findById(agentId)
                .filter(u -> u.getRole() == UserRole.AGENT)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy nhân viên hỗ trợ"));

        Instant now = Instant.now();
        agent.setEnabled(enabled, now);

        // BR-16: Immediately revoke all active refresh sessions when disabling an agent
        if (!enabled) {
            authSessionRepository.revokeAllActiveByUserId(agentId, now);
        }

        Map<UUID, Long> openCounts = loadOpenTicketCounts(List.of(agentId));
        return AgentSummaryDto.from(agent, openCounts.getOrDefault(agentId, 0L));
    }

    private Map<UUID, Long> loadOpenTicketCounts(List<UUID> agentIds) {
        Map<UUID, Long> counts = new HashMap<>();
        if (agentIds == null || agentIds.isEmpty()) {
            return counts;
        }
        for (Object[] row : userRepository.countOpenTicketsByAgentIds(agentIds)) {
            if (row[0] instanceof UUID id && row[1] instanceof Number count) {
                counts.put(id, count.longValue());
            } else if (row[0] != null && row[1] instanceof Number count) {
                counts.put(UUID.fromString(row[0].toString()), count.longValue());
            }
        }
        return counts;
    }

    private User findUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy tài khoản người dùng"));
    }
}
