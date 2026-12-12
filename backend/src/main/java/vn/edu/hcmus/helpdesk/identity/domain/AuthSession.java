package vn.edu.hcmus.helpdesk.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Refresh token session entity mapped to table {@code auth_sessions} (Template 2 Section 3.3.1 & Table 4.2).
 */
@Entity
@Table(name = "auth_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthSession {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "family_id", nullable = false, updatable = false)
    private UUID familyId;

    @Column(name = "refresh_token_hash", nullable = false, length = 128, unique = true)
    private String refreshTokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    private AuthSession(UUID id, UUID familyId, UUID userId, String refreshTokenHash, Instant expiresAt, Instant now) {
        this.id = id;
        this.familyId = familyId;
        this.userId = userId;
        this.refreshTokenHash = refreshTokenHash;
        this.expiresAt = expiresAt;
        this.createdAt = now;
    }

    public static AuthSession create(UUID userId, String refreshTokenHash, Instant expiresAt, Instant now) {
        return create(userId, refreshTokenHash, expiresAt, now, null);
    }

    public static AuthSession create(UUID userId, String refreshTokenHash, Instant expiresAt, Instant now, UUID familyId) {
        UUID id = UUID.randomUUID();
        return new AuthSession(id, familyId == null ? id : familyId, userId, refreshTokenHash, expiresAt, now);
    }

    public boolean isActive(Instant now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }

    public void revoke(Instant now) {
        if (this.revokedAt == null) {
            this.revokedAt = now;
        }
        this.lastUsedAt = now;
    }
}
