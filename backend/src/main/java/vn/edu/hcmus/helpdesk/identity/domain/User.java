package vn.edu.hcmus.helpdesk.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hcmus.helpdesk.common.security.UserRole;

import java.time.Instant;
import java.util.UUID;

/**
 * User account entity mapped to table {@code users} (Template 2 Section 3.3.1 & Table 4.1).
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "credential_version", nullable = false)
    private long credentialVersion;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private UserRole role;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private User(
            UUID id,
            String email,
            String passwordHash,
            String fullName,
            UserRole role,
            boolean enabled,
            Instant now
    ) {
        this.id = id;
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.fullName = fullName.trim();
        this.role = role;
        this.enabled = enabled;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static User createCustomer(String email, String passwordHash, String fullName, Instant now) {
        return new User(UUID.randomUUID(), email, passwordHash, fullName, UserRole.CUSTOMER, true, now);
    }

    public static User createAgent(String email, String passwordHash, String fullName, Instant now) {
        return new User(UUID.randomUUID(), email, passwordHash, fullName, UserRole.AGENT, true, now);
    }

    public static User createAdmin(String email, String passwordHash, String fullName, Instant now) {
        return new User(UUID.randomUUID(), email, passwordHash, fullName, UserRole.ADMIN, true, now);
    }

    public void updateProfile(String fullName, Instant now) {
        this.fullName = fullName.trim();
        this.updatedAt = now;
    }

    public void changePasswordHash(String newPasswordHash, Instant now) {
        this.passwordHash = newPasswordHash;
        this.credentialVersion++;
        this.updatedAt = now;
    }

    public void setEnabled(boolean enabled, Instant now) {
        this.enabled = enabled;
        this.updatedAt = now;
    }

    public boolean isLocked(Instant now) {
        return this.lockedUntil != null && this.lockedUntil.isAfter(now);
    }

    public boolean recordFailedLogin(int maxAttempts, long lockDurationMinutes, Instant now) {
        if (this.lockedUntil != null && !this.lockedUntil.isAfter(now)) {
            this.failedLoginAttempts = 0;
            this.lockedUntil = null;
        }
        this.failedLoginAttempts += 1;
        this.updatedAt = now;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockedUntil = now.plusSeconds(lockDurationMinutes * 60L);
            return true;
        }
        return false;
    }

    public void resetLoginLockout(Instant now) {
        if (this.failedLoginAttempts != 0 || this.lockedUntil != null) {
            this.failedLoginAttempts = 0;
            this.lockedUntil = null;
            this.updatedAt = now;
        }
    }

    public static String normalizeEmail(String rawEmail) {
        return rawEmail == null ? "" : rawEmail.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
