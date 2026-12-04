package com.example.authentication_system.usermanager;

public record ChangePasswordRequest(
        String email,
        String oldPassword,
        String newPassword
) {
}
