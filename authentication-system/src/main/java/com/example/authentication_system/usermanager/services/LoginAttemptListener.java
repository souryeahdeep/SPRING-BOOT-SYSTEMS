package com.example.authentication_system.usermanager.services;

import com.example.authentication_system.usermanager.models.User;
import com.example.authentication_system.usermanager.repo.UserRepo;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Connects Spring Security's login result to the lockout counters.
 * A locked account is rejected by Spring before the password check, so it never reaches the
 * bad-credentials event and its lock is not extended by further attempts.
 */
@Component
class LoginAttemptListener {

    private final UserRepo users;
    private final LoginAttemptService attempts;

    LoginAttemptListener(UserRepo users, LoginAttemptService attempts) {
        this.users = users;
        this.attempts = attempts;
    }

    @EventListener
    void onBadCredentials(AuthenticationFailureBadCredentialsEvent event) {
        Authentication auth = event.getAuthentication();
        // Only form-login style attempts: the principal is the submitted email.
        if (!(auth instanceof UsernamePasswordAuthenticationToken) || auth.getName() == null) return;
        users.findByEmail(User.normalizeEmail(auth.getName())).ifPresent(u -> {
            if (!u.isLocked(Instant.now())) attempts.recordFailure(u.getId());
        });
    }

    @EventListener
    void onSuccess(AuthenticationSuccessEvent event) {
        Authentication auth = event.getAuthentication();
        if (!(auth instanceof UsernamePasswordAuthenticationToken)) return;   // ignore JWT/client auth
        if (!(auth.getPrincipal() instanceof org.springframework.security.core.userdetails.User principal)) return;
        try {
            UUID subject = UUID.fromString(principal.getUsername());          // our principal name IS the subject
            users.findBySubject(subject).ifPresent(u -> attempts.recordSuccess(u.getId()));
        } catch (IllegalArgumentException ignored) {
            // not one of our users
        }
    }
}
