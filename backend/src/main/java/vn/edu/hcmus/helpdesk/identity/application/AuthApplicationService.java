package vn.edu.hcmus.helpdesk.identity.application;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.AuthTokenResponse;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.LoginRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.RegisterRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.UserProfileDto;
import vn.edu.hcmus.helpdesk.identity.domain.AuthSession;
import vn.edu.hcmus.helpdesk.identity.domain.User;
import vn.edu.hcmus.helpdesk.identity.infrastructure.AuthSessionRepository;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;

import java.time.Instant;
import java.util.Map;

/**
 * Handles customer registration, login, atomic refresh-token rotation, and logout (UC-01, UC-02).
 */
@Service
public class AuthApplicationService {

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final int maxFailedAttempts;
    private final long lockDurationMinutes;

    public AuthApplicationService(
            UserRepository userRepository,
            AuthSessionRepository authSessionRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider
    ) {
        this(userRepository, authSessionRepository, passwordEncoder, jwtTokenProvider, 5, 15L);
    }

    @Autowired
    public AuthApplicationService(
            UserRepository userRepository,
            AuthSessionRepository authSessionRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            @Value("${app.security.lockout.max-attempts:5}") int maxFailedAttempts,
            @Value("${app.security.lockout.duration-minutes:15}") long lockDurationMinutes
    ) {
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.maxFailedAttempts = Math.max(maxFailedAttempts, 1);
        this.lockDurationMinutes = Math.max(lockDurationMinutes, 1L);
    }

    @Transactional
    public UserProfileDto register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new AppException(
                    ErrorCode.VALIDATION_FAILED,
                    "Mật khẩu và xác nhận mật khẩu không khớp",
                    HttpStatus.BAD_REQUEST,
                    Map.of("confirmPassword", "Xác nhận mật khẩu không khớp")
            );
        }

        String normalizedEmail = User.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw AppException.conflict(
                    ErrorCode.EMAIL_ALREADY_EXISTS,
                    "Địa chỉ email này đã được đăng ký"
            );
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User customer = User.createCustomer(normalizedEmail, passwordHash, request.fullName(), Instant.now());
        return UserProfileDto.from(userRepository.save(customer));
    }

    @Transactional(noRollbackFor = AppException.class)
    public IssuedAuthTokens login(LoginRequest request) {
        Instant now = Instant.now();
        String normalizedEmail = User.normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCaseForUpdate(normalizedEmail)
                .orElseThrow(() -> AppException.unauthorized(
                        ErrorCode.INVALID_CREDENTIALS,
                        "Email hoặc mật khẩu không chính xác"
                ));

        if (user.isLocked(now)) {
            throw accountLockedException(user.getLockedUntil());
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            boolean lockedNow = user.recordFailedLogin(maxFailedAttempts, lockDurationMinutes, now);
            userRepository.save(user);
            if (lockedNow) {
                throw accountLockedException(user.getLockedUntil());
            }
            throw AppException.unauthorized(
                    ErrorCode.INVALID_CREDENTIALS,
                    "Email hoặc mật khẩu không chính xác"
            );
        }

        if (!user.isEnabled()) {
            throw AppException.forbidden(
                    ErrorCode.ACCOUNT_DISABLED,
                    "Tài khoản đã bị vô hiệu hóa"
            );
        }

        user.resetLoginLockout(now);
        return issueNewSession(user, now);
    }

    private AppException accountLockedException(Instant lockedUntil) {
        return new AppException(
                ErrorCode.ACCOUNT_LOCKED,
                "Tài khoản tạm thời bị khóa do nhập sai mật khẩu quá " + maxFailedAttempts + " lần. Vui lòng thử lại sau.",
                HttpStatus.LOCKED,
                Map.of("lockedUntil", lockedUntil.toString())
        );
    }

    @Transactional
    public IssuedAuthTokens rotateRefreshSession(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw AppException.unauthorized(ErrorCode.UNAUTHORIZED, "Thiếu refresh token");
        }

        Instant now = Instant.now();
        String tokenHash = jwtTokenProvider.hashRefreshToken(rawRefreshToken);
        AuthSession existingSession = authSessionRepository.findByRefreshTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> AppException.unauthorized(
                        ErrorCode.REFRESH_TOKEN_REVOKED,
                        "Phiên đăng nhập không tồn tại hoặc đã bị thu hồi"
                ));

        if (!existingSession.isActive(now)) {
            throw AppException.unauthorized(
                    ErrorCode.REFRESH_TOKEN_REVOKED,
                    "Phiên đăng nhập đã hết hạn hoặc bị thu hồi"
            );
        }

        User user = userRepository.findById(existingSession.getUserId())
                .orElseThrow(() -> AppException.unauthorized(
                        ErrorCode.UNAUTHORIZED,
                        "Tài khoản không còn tồn tại"
                ));

        if (!user.isEnabled()) {
            existingSession.revoke(now);
            throw AppException.forbidden(
                    ErrorCode.ACCOUNT_DISABLED,
                    "Tài khoản đã bị vô hiệu hóa"
            );
        }

        // Atomic rotation: revoke previous session and issue a new one in the same transaction
        existingSession.revoke(now);
        return issueNewSession(user, now);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = jwtTokenProvider.hashRefreshToken(rawRefreshToken);
        authSessionRepository.findByRefreshTokenHash(tokenHash)
                .ifPresent(session -> session.revoke(Instant.now()));
    }

    private IssuedAuthTokens issueNewSession(User user, Instant now) {
        String rawRefreshToken = jwtTokenProvider.generateOpaqueRefreshToken();
        String refreshHash = jwtTokenProvider.hashRefreshToken(rawRefreshToken);
        long refreshTtl = jwtTokenProvider.getRefreshTokenExpirationSeconds();

        AuthSession session = AuthSession.create(
                user.getId(),
                refreshHash,
                now.plusSeconds(refreshTtl),
                now
        );
        authSessionRepository.save(session);

        String accessToken = jwtTokenProvider.generateAccessToken(user, now);
        AuthTokenResponse body = new AuthTokenResponse(
                accessToken,
                jwtTokenProvider.getAccessTokenExpirationSeconds(),
                UserProfileDto.from(user)
        );
        return new IssuedAuthTokens(body, rawRefreshToken, refreshTtl);
    }

    public record IssuedAuthTokens(
            AuthTokenResponse body,
            String rawRefreshToken,
            long refreshMaxAgeSeconds
    ) {}
}
