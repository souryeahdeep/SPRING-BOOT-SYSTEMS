package com.example.authentication_system.usermanager;


public record UserDTO(
        String username,
        String password,
        String email) {
}
