package com.example.authentication_system.usermanager.services;

import com.example.authentication_system.usermanager.UserStatusChangedEvent;
import com.example.authentication_system.usermanager.exceptions.DuplicateAccountException;
import com.example.authentication_system.usermanager.UserStatus;
import com.example.authentication_system.usermanager.dtos.UserDTO;
import com.example.authentication_system.usermanager.dtos.UserDtos;
import com.example.authentication_system.usermanager.models.User;
import com.example.authentication_system.usermanager.repo.UserRepo;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.Set;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepo users;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService attempts;
    private final ApplicationEventPublisher events;

    public UserService(UserRepo users, PasswordEncoder passwordEncoder,
                       LoginAttemptService attempts, ApplicationEventPublisher events) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.attempts = attempts;
        this.events = events;
    }

    /**
     * Creates the account. The caller learns whether an email/username is taken (409). Once email
     * verification exists, switch to a generic response to avoid account enumeration.
     */
    @Transactional
    public UUID register(UserDTO dto) {
        String email = User.normalizeEmail(dto.email());
        String username = dto.username().trim();
        if (users.existsByEmail(email) || users.existsByUsername(username)) {
            throw new DuplicateAccountException();
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(dto.password()));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {      // lost a race with a concurrent registration
            throw new DuplicateAccountException();
        }
        return user.getSubject();
    }

    @Transactional(readOnly = true)
    public UserDtos.Me me(UUID subject) {
        User u = load(subject);
        return new UserDtos.Me(u.getSubject(), u.getUsername(), u.getEmail(), u.isEmailVerified(),
                u.getStatus(), u.getCreatedAt(), Set.copyOf(u.getRoles()));
    }

    /**
     * Self-service deactivation. Re-checks the password, and wrong guesses feed the same lockout
     * as the login form (noRollbackFor keeps the counter increment when we throw).
     */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void deactivateSelf(UUID subject, String rawPassword) {
        User u = load(subject);
        if (u.isLocked(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.LOCKED, "Account is temporarily locked.");
        }
        if (!passwordEncoder.matches(rawPassword, u.getPassword())) {
            attempts.recordFailure(u.getId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Password confirmation failed.");
        }
        u.deactivate();
        users.save(u);
        events.publishEvent(new UserStatusChangedEvent(u.getSubject(), UserStatus.DEACTIVATED));
    }

    /** Operator action. */
    @Transactional
    public void suspend(UUID target, UUID actor) {
        if (target.equals(actor)) throw new IllegalArgumentException("You cannot suspend your own account.");
        User u = load(target);
        u.suspend();
        users.save(u);
        events.publishEvent(new UserStatusChangedEvent(u.getSubject(), UserStatus.SUSPENDED));
    }

    /** Operator action: lifts a suspension or reactivates a self-deactivated account. */
    @Transactional
    public void restore(UUID target) {
        User u = load(target);
        switch (u.getStatus()) {
            case SUSPENDED -> u.unsuspend();
            case DEACTIVATED -> u.reactivate();
            default -> throw new IllegalStateException("Account is not suspended or deactivated.");
        }
        users.save(u);
        events.publishEvent(new UserStatusChangedEvent(u.getSubject(), UserStatus.ACTIVE));
    }

    private User load(UUID subject) {
        return users.findBySubject(subject)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}