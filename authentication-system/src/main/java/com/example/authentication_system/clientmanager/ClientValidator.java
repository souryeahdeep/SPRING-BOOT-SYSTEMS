package com.example.authentication_system.clientmanager;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;

@Component
public class ClientValidator {

    private static final Set<String> ALLOWED_GRANTS =
            Set.of("authorization_code", "refresh_token", "client_credentials");
    private static final Set<String> SECRET_METHODS =
            Set.of("client_secret_basic", "client_secret_post");
    private static final Set<String> LOOPBACK = Set.of("localhost", "127.0.0.1", "[::1]");

    private final Set<String> scopeCatalog;

    public ClientValidator(@Value("${identityforge.client.allowed-scopes:openid,profile,email}")
                           Set<String> scopeCatalog) {
        this.scopeCatalog = scopeCatalog;
    }

    public void validate(ClientType type, Set<String> grants, Set<String> authMethods,
                         Set<String> redirects, Set<String> postLogout, Set<String> scopes,
                         String logoUrl) {
        if (grants.contains("password"))
            throw bad("The password (ROPC) grant is not supported.");
        if (!ALLOWED_GRANTS.containsAll(grants))
            throw bad("Unsupported grant type. Allowed: " + ALLOWED_GRANTS);
        if (grants.contains("refresh_token") && !grants.contains("authorization_code"))
            throw bad("refresh_token requires authorization_code.");

        if (type == ClientType.PUBLIC) {
            if (grants.contains("client_credentials"))
                throw bad("Public clients cannot use client_credentials.");
            if (!authMethods.equals(Set.of("none")))
                throw bad("Public clients must use authentication method 'none'.");
        } else {
            if (authMethods.isEmpty() || !SECRET_METHODS.containsAll(authMethods))
                throw bad("Confidential clients must use one of " + SECRET_METHODS);
        }

        if (grants.contains("authorization_code") && redirects.isEmpty())
            throw bad("At least one redirect URI is required for authorization_code.");
        redirects.forEach(this::validateUri);
        postLogout.forEach(this::validateUri);

        if (scopes.isEmpty() || !scopeCatalog.containsAll(scopes))
            throw bad("Scopes must be a non-empty subset of " + scopeCatalog);

        if (logoUrl != null && !logoUrl.isBlank() && !logoUrl.startsWith("https://"))
            throw bad("logoUrl must use https.");
    }

    /** Exact-match URIs only: absolute, no fragment, no wildcard, https (http only on loopback). */
    void validateUri(String uri) {
        URI u;
        try { u = new URI(uri); } catch (URISyntaxException e) { throw bad("Invalid URI: " + uri); }
        if (!u.isAbsolute() || u.getFragment() != null || uri.contains("*"))
            throw bad("URI must be absolute, without fragment or wildcard: " + uri);
        boolean loopback = u.getHost() != null && LOOPBACK.contains(u.getHost());
        boolean ok = "https".equals(u.getScheme()) || ("http".equals(u.getScheme()) && loopback);
        if (!ok) throw bad("URI must use https (http only for loopback): " + uri);
    }

    private static IllegalArgumentException bad(String m) { return new IllegalArgumentException(m); }
}
