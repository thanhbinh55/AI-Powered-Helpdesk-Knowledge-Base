package vn.edu.hcmus.helpdesk.identity.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.identity.domain.User;
import vn.edu.hcmus.helpdesk.identity.infrastructure.AuthSessionRepository;
import vn.edu.hcmus.helpdesk.identity.infrastructure.IdentityMail;
import vn.edu.hcmus.helpdesk.identity.infrastructure.AbstractEmailCheck;
import vn.edu.hcmus.helpdesk.identity.infrastructure.IdentityRateLimits;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class IdentityEmailService {
    private enum Purpose { VERIFY, RESET }

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final AuthSessionRepository sessions;
    private final JwtTokenProvider tokens;
    private final PasswordEncoder passwords;
    private final PasswordPolicy passwordPolicy;
    private final IdentityRateLimits limits;
    private final IdentityMail mail;
    private final AbstractEmailCheck emailCheck;
    private final int mailPerHour;
    private final long cooldown;
    private final long verifyTtl;
    private final long resetTtl;

    public IdentityEmailService(JdbcTemplate jdbc, UserRepository users, AuthSessionRepository sessions,
                                JwtTokenProvider tokens, PasswordEncoder passwords, PasswordPolicy passwordPolicy,
                                IdentityRateLimits limits,
                                IdentityMail mail, AbstractEmailCheck emailCheck,
                                @Value("${app.identity.mail-per-hour:3}") int mailPerHour,
                                @Value("${app.identity.mail-cooldown-seconds:60}") long cooldown,
                                @Value("${app.identity.verify-ttl-seconds:86400}") long verifyTtl,
                                @Value("${app.identity.reset-ttl-seconds:1800}") long resetTtl) {
        if (mailPerHour < 1 || cooldown < 1 || verifyTtl < 1 || resetTtl < 1) {
            throw new IllegalArgumentException("Identity email limits and expirations must be positive");
        }
        this.jdbc = jdbc;
        this.users = users;
        this.sessions = sessions;
        this.tokens = tokens;
        this.passwords = passwords;
        this.passwordPolicy = passwordPolicy;
        this.limits = limits;
        this.mail = mail;
        this.emailCheck = emailCheck;
        this.mailPerHour = mailPerHour;
        this.cooldown = cooldown;
        this.verifyTtl = verifyTtl;
        this.resetTtl = resetTtl;
    }

    public long verificationResendDelaySeconds() {
        return cooldown;
    }

    @Transactional
    public void startRegistration(String rawEmail, String name) {
        String email = publicEmail(rawEmail);
        String fullName = name.strip();
        if (fullName.length() < 2) PasswordPolicy.fail("fullName", "Họ và tên phải có ít nhất 2 ký tự");
        queueVerification(email, fullName);
    }

    @Transactional
    public void resendVerification(String rawEmail) {
        String email = publicEmail(rawEmail);
        queueVerification(email, null);
    }

    private void queueVerification(String email, String fullName) {
        requireMail();
        if (fullName != null) {
            switch (emailCheck.check(email)) {
                case INACTIVE_MAILBOX -> PasswordPolicy.fail("email",
                        "Địa chỉ email này có thể không tồn tại hoặc hộp thư đã ngừng hoạt động. Vui lòng kiểm tra lại.");
                case MAIL_DOMAIN_UNAVAILABLE -> PasswordPolicy.fail("email",
                        "Chưa tìm thấy máy chủ nhận thư cho tên miền này. Kiểm tra phần sau dấu @ hoặc thử lại sau.");
                case BUSY -> throw new AppException(ErrorCode.AUTH_RATE_LIMITED,
                        "Dịch vụ kiểm tra email đang bận. Hãy thử lại sau 3 giây.",
                        HttpStatus.TOO_MANY_REQUESTS, Map.of("retryAfterSeconds", 3, "emailCheckBusy", true));
                case NONE -> { }
            }
        }
        if (!allowMail(Purpose.VERIFY, email)) return;
        if (users.existsByEmailIgnoreCase(email)) return;
        if (fullName == null) {
            var names = jdbc.queryForList("""
                    SELECT full_name FROM identity_email_actions WHERE purpose = 'VERIFY' AND email = ?
                    """, String.class, email);
            if (names.isEmpty()) return;
            fullName = names.getFirst();
        }
        String token = store(Purpose.VERIFY, email, fullName, null, verifyTtl);
        mail.verification(email, token);
    }

    @Transactional
    public void requestReset(String rawEmail) {
        String email = User.normalizeEmail(rawEmail);
        requireMail();
        if (!allowMail(Purpose.RESET, email)) return;
        users.findByEmailIgnoreCase(email).filter(User::isEnabled).ifPresent(user -> {
            String token = store(Purpose.RESET, email, null, user, resetTtl);
            mail.reset(email, token);
        });
    }

    @Transactional
    public void verify(String token, String password, String confirmation) {
        String hash = tokens.hashRefreshToken(token);
        var matches = jdbc.query("""
                DELETE FROM identity_email_actions WHERE purpose = 'VERIFY' AND token_hash = ?
                  AND expires_at > statement_timestamp() RETURNING email, full_name
                """, (rs, row) -> new Registration(rs.getString("email"), rs.getString("full_name")), hash);
        if (matches.isEmpty()) throw invalidLink();
        Registration registration = matches.getFirst();
        PasswordPolicy.confirm(password, confirmation);
        passwordPolicy.validate("password", password);
        if (users.existsByEmailIgnoreCase(registration.email())) throw invalidLink();
        User user = User.createCustomer(registration.email(), passwords.encode(password), registration.fullName(), Instant.now());
        int inserted = jdbc.update("""
                INSERT INTO users (id, email, password_hash, full_name, role, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'CUSTOMER', ?, ?) ON CONFLICT DO NOTHING
                """, user.getId(), user.getEmail(), user.getPasswordHash(), user.getFullName(),
                Timestamp.from(user.getCreatedAt()), Timestamp.from(user.getUpdatedAt()));
        if (inserted == 0) throw invalidLink();
    }

    @Transactional
    public void reset(String token, String password, String confirmation) {
        String hash = tokens.hashRefreshToken(token);
        var matches = jdbc.queryForList("""
                SELECT user_id FROM identity_email_actions WHERE purpose = 'RESET' AND token_hash = ?
                  AND expires_at > statement_timestamp()
                """, UUID.class, hash);
        if (matches.isEmpty()) throw invalidLink();
        User user = users.findByIdForUpdate(matches.getFirst()).filter(User::isEnabled)
                .orElseThrow(IdentityEmailService::invalidLink);
        int consumed = jdbc.update("""
                DELETE FROM identity_email_actions WHERE purpose = 'RESET' AND token_hash = ?
                  AND user_id = ? AND credential_version = ? AND expires_at > statement_timestamp()
                """, hash, user.getId(), user.getCredentialVersion());
        if (consumed == 0) throw invalidLink();
        PasswordPolicy.confirm(password, confirmation);
        passwordPolicy.validate("password", password);
        Instant now = Instant.now();
        user.changePasswordHash(passwords.encode(password), now);
        user.resetLoginLockout(now);
        jdbc.update("DELETE FROM identity_email_actions WHERE purpose = 'RESET' AND user_id = ?", user.getId());
        sessions.revokeAllActiveByUserId(user.getId(), now);
        if (mail.configured()) mail.changed(user.getEmail());
    }

    private boolean allowMail(Purpose purpose, String address) {
        String scope = purpose.name();
        return limits.startCooldown(scope + "-mail-gap", address, cooldown)
                && limits.reserveMail(scope, address, mailPerHour);
    }

    private String store(Purpose purpose, String email, String fullName, User user, long ttl) {
        String token = tokens.generateOpaqueRefreshToken();
        jdbc.update("""
                INSERT INTO identity_email_actions (purpose, email, token_hash, expires_at, full_name, user_id, credential_version)
                VALUES (?, ?, ?, statement_timestamp() + make_interval(secs => ?), ?, ?, ?)
                ON CONFLICT (purpose, email) DO UPDATE SET token_hash = EXCLUDED.token_hash,
                  expires_at = EXCLUDED.expires_at, full_name = EXCLUDED.full_name,
                  user_id = EXCLUDED.user_id, credential_version = EXCLUDED.credential_version
                """, purpose.name(), email, tokens.hashRefreshToken(token), ttl, fullName,
                user == null ? null : user.getId(), user == null ? null : user.getCredentialVersion());
        return token;
    }

    private void requireMail() {
        if (!mail.configured()) throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR,
                "Dịch vụ email hiện không khả dụng. Vui lòng thử lại sau.", HttpStatus.SERVICE_UNAVAILABLE);
    }

    private static String publicEmail(String value) {
        String email = User.normalizeEmail(value);
        if (!email.substring(email.lastIndexOf('@') + 1).contains(".")) {
            PasswordPolicy.fail("email", "Nhập địa chỉ email có tên miền đầy đủ, ví dụ ten@example.com.");
        }
        return email;
    }

    private static AppException invalidLink() {
        return AppException.badRequest(ErrorCode.INVALID_REQUEST, "Liên kết không hợp lệ hoặc đã hết hạn.");
    }

    private record Registration(String email, String fullName) {}
}
