package com.example.authentication_system.usermanager.models;

import com.example.authentication_system.usermanager.PlatformRole;
import com.example.authentication_system.usermanager.UserStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.Setter;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    /** Immutable public identifier: the OIDC `sub` and the client owner id. Never use email/username for this. */
    @Column(nullable = false, unique = true, updatable = false)
    private UUID subject = UUID.randomUUID();

    @Column(nullable = false, unique = true)
    private String username;

    /** BCrypt (or other adaptive) hash. Never the raw password. */
    @Column(nullable = false)
    private String password;

    /** Always stored trimmed and lower-cased. */
    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private boolean emailVerified = false;

    /** Defaults to ACTIVE until the email-verification flow ships; then default to PENDING_VERIFICATION. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private UserStatus status = UserStatus.ACTIVE;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant statusChangedAt;

    /** Used later to invalidate sessions/tokens issued before a password change or reset. */
    @Column(nullable = false)
    private Instant passwordChangedAt;

    // Lockout state. Mutated through UserRepo's atomic queries to avoid races between concurrent attempts.
    @Setter
    @Column(nullable = false)
    private int failedLoginAttempts = 0;

    /** null = not locked. Locked while this is in the future. */
    @Setter
    private Instant lockedUntil;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role", nullable = false, length = 40)
    @Enumerated(EnumType.STRING)
    private Set<PlatformRole> roles = new HashSet<>();

    // ---- lifecycle ----

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        if (this.passwordChangedAt == null) this.passwordChangedAt = now;
        normalize();
    }

    @PreUpdate
    void onUpdate() { normalize(); }

    private void normalize() {
        if (email != null) email = normalizeEmail(email);
        if (username != null) username = username.trim();
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    // ---- controlled mutators ----

    public void setUsername(String username) { this.username = username.trim(); }

    /** Changing the email invalidates its verification. */
    public void setEmail(String email) {
        this.email = normalizeEmail(email);
        this.emailVerified = false;
    }

    /** Pass the ENCODED password. */
    public void setPassword(String encodedPassword) {
        this.password = encodedPassword;
        this.passwordChangedAt = Instant.now();
    }

    public void markEmailVerified() {
        this.emailVerified = true;
        if (status == UserStatus.PENDING_VERIFICATION) changeStatus(UserStatus.ACTIVE);
    }

    /** User-initiated. A suspended account cannot be moved by the user. */
    public void deactivate() {
        if (status == UserStatus.SUSPENDED)
            throw new IllegalStateException("Account is suspended.");
        changeStatus(UserStatus.DEACTIVATED);
    }

    /** User-initiated, only from DEACTIVATED. */
    public void reactivate() {
        if (status != UserStatus.DEACTIVATED)
            throw new IllegalStateException("Only a deactivated account can be reactivated.");
        changeStatus(UserStatus.ACTIVE);
    }

    /** Operator action. */
    public void suspend() { changeStatus(UserStatus.SUSPENDED); }

    /** Operator action. */
    public void unsuspend() {
        if (status != UserStatus.SUSPENDED)
            throw new IllegalStateException("Account is not suspended.");
        changeStatus(UserStatus.ACTIVE);
    }

    private void changeStatus(UserStatus next) {
        this.status = next;
        this.statusChangedAt = Instant.now();
    }

    // ---- queries ----

    public boolean isActive() { return status == UserStatus.ACTIVE; }

    public boolean isLocked(Instant now) { return lockedUntil != null && lockedUntil.isAfter(now); }

    public boolean hasRole(PlatformRole role) { return roles.contains(role); }

    /** TEMPORARY shim so existing UserService code compiles. Delete when active()/deactive() are replaced. */
    @Deprecated
    public void setActive(boolean active) {
        if (active) { if (status != UserStatus.ACTIVE) reactivate(); }
        else deactivate();
    }
}
