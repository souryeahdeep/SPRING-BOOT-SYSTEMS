package com.example.authentication_system.usermanager.dtos;

public record ChangePasswordRequest(
        String email,
        String oldPassword,
        String newPassword
) {
}
