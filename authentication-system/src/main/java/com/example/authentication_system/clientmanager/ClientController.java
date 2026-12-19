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


    private static final String WRITE = "isAuthenticated()";
    private static final String READ = "isAuthenticated()";

    private final ClientService service;

    public ClientController(ClientService service) { this.service = service; }

    /**
     * Registers a new application. It validates the request (redirect URIs, grants, scopes), generates the clientId, and generates a secret for confidential clients. The caller becomes the owner. It returns 201 with the client details, and the plaintext clientSecret is in this response only.
     * @param req
     * @param auth
     * @return
     */
    @PostMapping
    @PreAuthorize(WRITE)
    public ResponseEntity<ClientDtos.Created> register(@Valid @RequestBody ClientDtos.Create req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.register(req, ClientService.Actor.from(auth)));
    }

    /**
     * Lists the caller's own applications. Platform admins and support operators see all of them.
     * @param auth
     * @return
     */
    @GetMapping
    @PreAuthorize(READ)
    public List<ClientDtos.Response> list(Authentication auth) {
        return service.list(ClientService.Actor.from(auth));
    }

    /**
     * Returns one client's configuration. It never includes the secret.
     * @param clientId
     * @param auth
     * @return
     */
    @GetMapping("/{clientId}")
    @PreAuthorize(READ)
    public ClientDtos.Response get(@PathVariable String clientId, Authentication auth) {
        return service.get(clientId, ClientService.Actor.from(auth));
    }

    /**
     * Partially updates a client: name, description, logo, redirect URIs, post-logout URIs and scopes. Fields you omit stay unchanged, and the new values pass the same validation as registration. Client type and grant types can't be changed here.
     * @param clientId
     * @param req
     * @param auth
     * @return
     */
    @PatchMapping("/{clientId}")
    @PreAuthorize(WRITE)
    public ClientDtos.Response update(@PathVariable String clientId,
                                      @Valid @RequestBody ClientDtos.Update req, Authentication auth) {
        return service.update(clientId, req, ClientService.Actor.from(auth));
    }

    /**
     * Replaces the client's secret with a new one and returns it once. The old secret stops working immediately, with no overlap period. Public clients have no secret, so this is rejected for them.
     * @param clientId
     * @param auth
     * @return
     */
    @PostMapping("/{clientId}/rotate-secret")
    @PreAuthorize(WRITE)
    public ClientDtos.SecretRotated rotate(@PathVariable String clientId, Authentication auth) {
        return service.rotateSecret(clientId, ClientService.Actor.from(auth));
    }

    /**
     * Switches the client off. Argus stops recognizing it, and its stored authorizations and refresh tokens are deleted. The optional body takes a reason. It returns 204. There is no re-enable endpoint yet.
     * @param clientId
     * @param body
     * @param auth
     * @return
     */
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