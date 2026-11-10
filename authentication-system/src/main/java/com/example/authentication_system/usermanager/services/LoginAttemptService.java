package com.example.authentication_system.usermanager.services;

import com.example.authentication_system.usermanager.repo.UserRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Lockout bookkeeping. All counter changes are atomic SQL updates (see UserRepo). */
@Service
public class LoginAttemptService {

    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserRepo users;

    public LoginAttemptService(UserRepo users) { this.users = users; }

    @Transactional
    public void recordFailure(Long userId) {
        users.incrementFailedAttempts(userId);
        if (users.findFailedAttempts(userId) >= MAX_FAILED_ATTEMPTS) {
            users.lockUntil(userId, Instant.now().plus(LOCK_DURATION));
        }
    }

    @Transactional
    public void recordSuccess(Long userId) {
        users.clearFailures(userId);
    }
}
