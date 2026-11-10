package com.example.authentication_system.usermanager.dtos;

import com.example.authentication_system.usermanager.PlatformRole;
import com.example.authentication_system.usermanager.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public final class UserDtos {
    private UserDtos() {}

    public record Registered(UUID subject, String message) {
        public String username() {
            return message;
        }
    }

    public record Me(UUID subject, String username, String email, boolean emailVerified,
                     UserStatus status, Instant createdAt, Set<PlatformRole> roles) {}

    public record PasswordConfirmation(@NotBlank @Size(max = 72) String password) {}
}