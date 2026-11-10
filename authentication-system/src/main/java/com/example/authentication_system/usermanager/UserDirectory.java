package com.example.authentication_system.usermanager;

import com.example.authentication_system.usermanager.repo.UserRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/** Read-only view of a user for other modules (e.g. ID-token claims). Keeps UserRepo/User internal. */
@Service
public class UserDirectory {

    public record Profile(String subject, String username, String email, boolean emailVerified) {}

    private final UserRepo users;

    public UserDirectory(UserRepo users) { this.users = users; }

    @Transactional(readOnly = true)
    public Optional<Profile> findBySubject(String subject) {
        try {
            return users.findBySubject(UUID.fromString(subject))
                    .map(u -> new Profile(u.getSubject().toString(), u.getUsername(), u.getEmail(), u.isEmailVerified()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
