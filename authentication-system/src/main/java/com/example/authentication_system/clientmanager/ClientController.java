package com.example.authentication_system.clientmanager;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {

    // Any signed-in user may register and manage THEIR OWN applications.
    // Cross-owner access (PLATFORM_ADMIN write, SUPPORT_OPERATOR read) is enforced in ClientService.
    private static final String WRITE = "isAuthenticated()";
    private static final String READ = "isAuthenticated()";

    private final ClientService service;

    public ClientController(ClientService service) { this.service = service; }

    @PostMapping
    @PreAuthorize(WRITE)
    public ResponseEntity<ClientDtos.Created> register(@Valid @RequestBody ClientDtos.Create req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.register(req, ClientService.Actor.from(auth)));
    }

    @GetMapping
    @PreAuthorize(READ)
    public List<ClientDtos.Response> list(Authentication auth) {
        return service.list(ClientService.Actor.from(auth));
    }

    @GetMapping("/{clientId}")
    @PreAuthorize(READ)
    public ClientDtos.Response get(@PathVariable String clientId, Authentication auth) {
        return service.get(clientId, ClientService.Actor.from(auth));
    }

    @PatchMapping("/{clientId}")
    @PreAuthorize(WRITE)
    public ClientDtos.Response update(@PathVariable String clientId,
                                      @Valid @RequestBody ClientDtos.Update req, Authentication auth) {
        return service.update(clientId, req, ClientService.Actor.from(auth));
    }

    @PostMapping("/{clientId}/rotate-secret")
    @PreAuthorize(WRITE)
    public ClientDtos.SecretRotated rotate(@PathVariable String clientId, Authentication auth) {
        return service.rotateSecret(clientId, ClientService.Actor.from(auth));
    }

    @PostMapping("/{clientId}/disable")
    @PreAuthorize(WRITE)
    public ResponseEntity<Void> disable(@PathVariable String clientId,
                                        @Valid @RequestBody(required = false) ClientDtos.Disable body,
                                        Authentication auth) {
        service.disable(clientId, body == null ? null : body.reason(), ClientService.Actor.from(auth));
        return ResponseEntity.noContent().build();
    }

    @RestControllerAdvice(assignableTypes = ClientController.class)
    static class Errors {
        @ExceptionHandler(IllegalArgumentException.class)
        ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}