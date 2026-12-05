package com.example.authentication_system.usermanager.dtos;


public record UserDTO(
        String username,
        String password,
        String email) {
}
