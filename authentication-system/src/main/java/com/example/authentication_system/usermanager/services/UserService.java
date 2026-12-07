package com.example.authentication_system.usermanager.services;

import com.example.authentication_system.usermanager.AccountLockedException;
import com.example.authentication_system.usermanager.models.User;
import com.example.authentication_system.usermanager.dtos.UserDTO;
import com.example.authentication_system.usermanager.dtos.UserLogin;
import com.example.authentication_system.usermanager.repo.UserRepo;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class UserService {
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepo userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public String register(UserDTO userDTO) {
        // Implementation for registering a new user
        User user = new User();
        user.setEmail(userDTO.email());
        user.setPassword(passwordEncoder.encode(userDTO.password()));
        user.setUsername(userDTO.username());
        user.setCreatedAt(LocalDateTime.now());
        try {
            userRepo.save(user);
        } catch (Exception e) {
            return e.getMessage();
        }
        return "User registered successfully";
    }

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    @Transactional(noRollbackFor = AccountLockedException.class)
    public boolean login(UserLogin userLogin) {
        Optional<User> optionalUser = userRepo.findByEmail(userLogin.email());
        if (optionalUser.isEmpty()) {
            return false;
        }
        User user = optionalUser.get();
        LocalDateTime now = LocalDateTime.now();

        // 1. Currently locked?
        if (user.getLockedUntil() != null) {
            if (user.getLockedUntil().isAfter(now)) {
                throw new AccountLockedException(
                        "Account is locked. Try again after " + user.getLockedUntil());
            }
            // Lock expired: clear it
            user.setLockedUntil(null);
            user.setFailedLoginAttempts(0);
        }

        // 2. Deactivated accounts can't log in
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is deactivated");
        }

        // 3. Wrong password
        if (!passwordEncoder.matches(userLogin.password(), user.getPassword())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);

            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(now.plus(LOCK_DURATION));
                user.setFailedLoginAttempts(0);
                userRepo.save(user);
                throw new AccountLockedException(
                        "Too many failed attempts. Account locked for "
                                + LOCK_DURATION.toMinutes() + " minutes.");
            }
            userRepo.save(user);
            return false;
        }

        // 4. Success: reset the counter
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepo.save(user);
        return true;
    }
    @Transactional
    public boolean active(UserLogin userLogin) {
        User user = authenticate(userLogin);

        if (user.isActive()) {
            return false; // already active, nothing to do
        }
        user.setActive(true);
        user.setDeactivatedAt(null);
        userRepo.save(user);
        return true;
    }

    @Transactional
    public boolean deactive(UserLogin userLogin) {
        User user = authenticate(userLogin);

        if (!user.isActive()) {
            return false; // already deactivated
        }
        user.setActive(false);
        user.setDeactivatedAt(LocalDateTime.now());
        userRepo.save(user);
        return true;
    }

    private User authenticate(UserLogin userLogin) {
        User user = userRepo.findByEmail(userLogin.email())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        if (!passwordEncoder.matches(userLogin.password(), user.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        return user;
    }
}
