package com.example.authentication_system.clientmanager;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.Set;

public final class ClientDtos {
    private ClientDtos() {}

    public record Create(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 1000) String description,
            @Size(max = 500) String logoUrl,
            @NotNull ClientType clientType,
            @NotEmpty Set<String> grantTypes,
            Set<String> authMethods,              // optional; defaulted by client type
            Set<String> redirectUris,
            Set<String> postLogoutRedirectUris,
            @NotEmpty Set<String> scopes) {}

    public record Update(
            @Size(max = 150) String name,
            @Size(max = 1000) String description,
            @Size(max = 500) String logoUrl,
            Set<String> redirectUris,
            Set<String> postLogoutRedirectUris,
            Set<String> scopes) {}

    public record Disable(@Size(max = 500) String reason) {}

    public record Response(
            String clientId, String name, String description, String logoUrl,
            ClientType clientType, ClientStatus status,
            Set<String> grantTypes, Set<String> authMethods,
            Set<String> redirectUris, Set<String> postLogoutRedirectUris, Set<String> scopes,
            Instant createdAt, Instant updatedAt) {}

    /** The plaintext secret appears here once and is never retrievable again. */
    public record Created(Response client, String clientSecret) {}

    public record SecretRotated(String clientId, String clientSecret) {}
}
