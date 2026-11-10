package com.example.authentication_system.usermanager.controllers;

import com.example.authentication_system.usermanager.services.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class AdminUserController {

    private final UserService service;

    public AdminUserController(UserService service) { this.service = service; }

    @PostMapping("/{subject}/suspend")
    public ResponseEntity<Void> suspend(@PathVariable UUID subject, Authentication auth) {
        service.suspend(subject, UUID.fromString(auth.getName()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{subject}/restore")
    public ResponseEntity<Void> restore(@PathVariable UUID subject) {
        service.restore(subject);
        return ResponseEntity.noContent().build();
    }
}
