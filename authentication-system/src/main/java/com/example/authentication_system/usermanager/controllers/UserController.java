package com.example.authentication_system.usermanager.controllers;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication_system.usermanager.dtos.UserDTO;
import com.example.authentication_system.usermanager.dtos.UserDtos;
import com.example.authentication_system.usermanager.services.UserService;

import jakarta.validation.Valid;

@RestController
public class UserController {

    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    /** Public. */
    @PostMapping("/api/auth/register")
    public ResponseEntity<UserDtos.Registered> register(@Valid @RequestBody UserDTO dto) {
        UUID subject = service.register(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UserDtos.Registered(subject, "Account created."));
    }

    /** Requires a bearer token with the management scope; auth.getName() is the JWT `sub` = user subject. */
    @GetMapping("/api/v1/me")
    public UserDtos.Me me(Authentication auth) {
        return service.me(UUID.fromString(auth.getName()));
    }

    @PostMapping("/api/v1/me/deactivate")
    public ResponseEntity<Void> deactivate(@Valid @RequestBody UserDtos.PasswordConfirmation body,
                                           Authentication auth) {
        service.deactivateSelf(UUID.fromString(auth.getName()), body.password());
        return ResponseEntity.noContent().build();
    }
}