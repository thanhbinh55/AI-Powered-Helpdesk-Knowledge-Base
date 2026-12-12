package vn.edu.hcmus.helpdesk.identity.infrastructure;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Component
@Slf4j
public class IdentityRateLimits {
    private final JdbcTemplate jdbc;
    private final SecretKeySpec key;

    public IdentityRateLimits(JdbcTemplate jdbc, @Value("${app.jwt.secret}") String secret) {
        this.jdbc = jdbc;
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public String client(HttpServletRequest request) {
        // The servlet container supplies the peer address. Never consume raw forwarded headers here.
        return request.getRemoteAddr();
    }

    public void require(String scope, String subject, int max, long seconds) {
        int retry = attempt(scope, subject, max, seconds);
        if (retry > 0) {
            throw new AppException(ErrorCode.AUTH_RATE_LIMITED, "Bạn thao tác quá nhanh. Vui lòng thử lại sau.",
                    HttpStatus.TOO_MANY_REQUESTS, Map.of("retryAfterSeconds", retry));
        }
    }

    public int attempt(String scope, String subject, int max, long seconds) {
        try {
            int retry = jdbc.queryForObject("""
                    WITH t AS (SELECT floor(extract(epoch FROM statement_timestamp()))::bigint AS epoch),
                    counted AS (
                        INSERT INTO identity_rate_limits(scope, subject_key, bucket, hits, expires_at)
                        SELECT ?, ?, epoch / ?, 1, to_timestamp((epoch / ? + 1) * ?) FROM t
                        ON CONFLICT (scope, subject_key, bucket)
                        DO UPDATE SET hits = identity_rate_limits.hits + 1
                        WHERE identity_rate_limits.hits < ?
                        RETURNING hits
                    )
                    SELECT CASE WHEN EXISTS (SELECT 1 FROM counted) THEN 0
                           ELSE (? - epoch % ?)::int END FROM t
                    """, Integer.class, scope, digest(subject), seconds, seconds, seconds, max, seconds, seconds);
            if (retry > 0) log.info("Identity rate limit reached scope={}", scope);
            return retry;
        } catch (DataAccessException ex) {
            log.warn("Identity rate limiter unavailable scope={}", scope);
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "Dịch vụ tài khoản tạm thời không khả dụng.",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    public boolean startCooldown(String scope, String subject, long seconds) {
        try {
            return jdbc.update("""
                    INSERT INTO identity_rate_limits(scope, subject_key, bucket, hits, expires_at)
                    VALUES (?, ?, 0, 1, statement_timestamp() + make_interval(secs => ?))
                    ON CONFLICT (scope, subject_key, bucket) DO UPDATE SET expires_at = EXCLUDED.expires_at
                    WHERE identity_rate_limits.expires_at <= statement_timestamp()
                    """, scope, digest(subject), seconds) != 0;
        } catch (DataAccessException ex) {
            log.warn("Identity rate limiter unavailable scope={}", scope);
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "Dịch vụ tài khoản tạm thời không khả dụng.",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    // Caller holds the mailbox cooldown row lock in its transaction.
    public boolean reserveMail(String scope, String address, int maxPerHour) {
        String subject = digest(address);
        return jdbc.update("""
                INSERT INTO identity_mail_usage(scope, subject_key)
                SELECT ?, ? WHERE (
                    SELECT count(*) FROM identity_mail_usage
                    WHERE scope = ? AND subject_key = ? AND sent_at > statement_timestamp() - interval '1 hour'
                ) < ?
                """, scope, subject, scope, subject, maxPerHour) != 0;
    }

    public String digest(String subject) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return java.util.HexFormat.of().formatHex(mac.doFinal(subject.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Identity rate limit key unavailable", ex);
        }
    }

    @Scheduled(initialDelay = 3_600_000, fixedDelay = 3_600_000)
    void cleanup() {
        jdbc.update("DELETE FROM identity_rate_limits WHERE expires_at < now()");
        jdbc.update("DELETE FROM identity_email_actions WHERE expires_at < now()");
        jdbc.update("DELETE FROM identity_mail_usage WHERE sent_at < now() - interval '1 hour'");
    }
}
