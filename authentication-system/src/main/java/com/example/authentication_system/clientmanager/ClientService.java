package com.example.authentication_system.clientmanager;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ClientService {

    /**
     * Who is calling. id MUST be the user's immutable subject (not email/username).
     * Roles are platform-level only (PLATFORM_ADMIN, SUPPORT_OPERATOR); ordinary users have none.
     */
    public record Actor(String id, boolean admin, boolean support) {
        public static Actor from(Authentication a) {
            Set<String> auth = new HashSet<>();
            a.getAuthorities().forEach(g -> auth.add(g.getAuthority()));
            return new Actor(a.getName(), auth.contains("ROLE_PLATFORM_ADMIN"), auth.contains("ROLE_SUPPORT_OPERATOR"));
        }
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcRegisteredClientRepository registered;
    private final ClientMetadataRepository metadata;
    private final ClientValidator validator;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    public ClientService(JdbcRegisteredClientRepository registered, ClientMetadataRepository metadata,
                         ClientValidator validator, PasswordEncoder encoder, JdbcTemplate jdbc,
                         ApplicationEventPublisher events) {
        this.registered = registered;
        this.metadata = metadata;
        this.validator = validator;
        this.encoder = encoder;
        this.jdbc = jdbc;
        this.events = events;
    }

    @Transactional
    public ClientDtos.Created register(ClientDtos.Create req, Actor actor) {
        Set<String> authMethods = req.authMethods() != null && !req.authMethods().isEmpty()
                ? req.authMethods()
                : (req.clientType() == ClientType.PUBLIC ? Set.of("none") : Set.of("client_secret_basic"));
        Set<String> redirects = orEmpty(req.redirectUris());
        Set<String> postLogout = orEmpty(req.postLogoutRedirectUris());

        validator.validate(req.clientType(), req.grantTypes(), authMethods, redirects, postLogout,
                req.scopes(), req.logoUrl());

        String clientId = "if_" + token(12);
        String secret = req.clientType() == ClientType.CONFIDENTIAL ? token(32) : null;

        RegisteredClient.Builder b = RegisteredClient.withId(UUID.randomUUID().toString()).clientId(clientId);
        if (secret != null) b.clientSecret(encoder.encode(secret));
        authMethods.forEach(m -> b.clientAuthenticationMethod(new ClientAuthenticationMethod(m)));
        req.grantTypes().forEach(g -> b.authorizationGrantType(new AuthorizationGrantType(g)));
        redirects.forEach(b::redirectUri);
        postLogout.forEach(b::postLogoutRedirectUri);
        req.scopes().forEach(b::scope);
        b.clientSettings(ClientSettings.builder().requireProofKey(true).build());
        b.tokenSettings(TokenSettings.builder()
                .accessTokenTimeToLive(Duration.ofMinutes(10))
                .refreshTokenTimeToLive(Duration.ofDays(7))
                .reuseRefreshTokens(false)          // rotate on use (reuse detection: Milestone 4)
                .build());
        RegisteredClient rc = b.build();

        registered.save(rc);
        ClientMetadata meta = metadata.save(new ClientMetadata(clientId, actor.id(), req.name(),
                req.description(), req.logoUrl(), req.clientType()));

        audit("CLIENT_CREATED", clientId, actor, Map.of("clientType", req.clientType().name()));
        return new ClientDtos.Created(toResponse(rc, meta), secret);
    }

    @Transactional(readOnly = true)
    public ClientDtos.Response get(String clientId, Actor actor) {
        ClientMetadata m = loadMetadata(clientId, actor, false);
        return toResponse(loadRegistered(clientId), m);
    }

    @Transactional(readOnly = true)
    public List<ClientDtos.Response> list(Actor actor) {
        List<ClientMetadata> all = (actor.admin() || actor.support())
                ? metadata.findAll() : metadata.findByOwnerId(actor.id());
        return all.stream().map(m -> toResponse(loadRegistered(m.getClientId()), m)).toList();
    }

    @Transactional
    public ClientDtos.Response update(String clientId, ClientDtos.Update req, Actor actor) {
        ClientMetadata m = loadMetadata(clientId, actor, true);
        RegisteredClient rc = loadRegistered(clientId);

        Set<String> redirects = req.redirectUris() != null ? req.redirectUris() : rc.getRedirectUris();
        Set<String> postLogout = req.postLogoutRedirectUris() != null ? req.postLogoutRedirectUris() : rc.getPostLogoutRedirectUris();
        Set<String> scopes = req.scopes() != null ? req.scopes() : rc.getScopes();
        String logo = req.logoUrl() != null ? req.logoUrl() : m.getLogoUrl();

        validator.validate(m.getClientType(), values(rc.getAuthorizationGrantTypes(), AuthorizationGrantType::getValue),
                values(rc.getClientAuthenticationMethods(), ClientAuthenticationMethod::getValue),
                redirects, postLogout, scopes, logo);

        RegisteredClient updated = RegisteredClient.from(rc)
                .redirectUris(s -> { s.clear(); s.addAll(redirects); })
                .postLogoutRedirectUris(s -> { s.clear(); s.addAll(postLogout); })
                .scopes(s -> { s.clear(); s.addAll(scopes); })
                .build();
        registered.save(updated);          // same id => update
        m.updateDetails(req.name(), req.description(), req.logoUrl());
        metadata.save(m);

        audit("CLIENT_UPDATED", clientId, actor, Map.of("changedFields", changedFields(req)));
        return toResponse(updated, m);
    }

    @Transactional
    public ClientDtos.SecretRotated rotateSecret(String clientId, Actor actor) {
        ClientMetadata m = loadMetadata(clientId, actor, true);
        if (m.getClientType() != ClientType.CONFIDENTIAL)
            throw new IllegalArgumentException("Public clients have no secret.");
        RegisteredClient rc = loadRegistered(clientId);
        String secret = token(32);
        registered.save(RegisteredClient.from(rc).clientSecret(encoder.encode(secret)).build());
        m.touch();
        metadata.save(m);
        audit("CLIENT_SECRET_ROTATED", clientId, actor, Map.of());
        return new ClientDtos.SecretRotated(clientId, secret);
    }

    /** Hides the client from the authorization server and revokes its outstanding authorizations (and tokens). */
    @Transactional
    public void disable(String clientId, String reason, Actor actor) {
        ClientMetadata m = loadMetadata(clientId, actor, true);
        RegisteredClient rc = loadRegistered(clientId);
        m.disable(reason);
        metadata.save(m);
        jdbc.update("delete from oauth2_authorization where registered_client_id = ?", rc.getId());
        audit("CLIENT_DISABLED", clientId, actor, Map.of("hasReason", reason != null && !reason.isBlank()));
    }

    // ---- helpers ----

    /** Non-owners get 404, not 403, so client IDs cannot be probed. */
    private ClientMetadata loadMetadata(String clientId, Actor actor, boolean write) {
        ClientMetadata m = metadata.findById(clientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found"));
        boolean allowed = actor.admin()
                || (!write && actor.support())
                || m.getOwnerId().equals(actor.id());
        if (!allowed) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found");
        return m;
    }

    private RegisteredClient loadRegistered(String clientId) {
        RegisteredClient rc = registered.findByClientId(clientId);
        if (rc == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found");
        return rc;
    }

    private ClientDtos.Response toResponse(RegisteredClient rc, ClientMetadata m) {
        return new ClientDtos.Response(rc.getClientId(), m.getName(), m.getDescription(), m.getLogoUrl(),
                m.getClientType(), m.getStatus(),
                values(rc.getAuthorizationGrantTypes(), AuthorizationGrantType::getValue),
                values(rc.getClientAuthenticationMethods(), ClientAuthenticationMethod::getValue),
                rc.getRedirectUris(), rc.getPostLogoutRedirectUris(), rc.getScopes(),
                m.getCreatedAt(), m.getUpdatedAt());
    }

    private static <T> Set<String> values(Set<T> in, Function<T, String> f) {
        Set<String> out = new HashSet<>();
        in.forEach(i -> out.add(f.apply(i)));
        return out;
    }

    private static Set<String> orEmpty(Set<String> s) { return s == null ? Set.of() : s; }

    private static List<String> changedFields(ClientDtos.Update r) {
        List<String> f = new ArrayList<>();
        if (r.name() != null) f.add("name");
        if (r.description() != null) f.add("description");
        if (r.logoUrl() != null) f.add("logoUrl");
        if (r.redirectUris() != null) f.add("redirectUris");
        if (r.postLogoutRedirectUris() != null) f.add("postLogoutRedirectUris");
        if (r.scopes() != null) f.add("scopes");
        return f;
    }

    private static String token(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private void audit(String type, String clientId, Actor actor, Map<String, Object> details) {
        events.publishEvent(new ClientAuditEvent(type, clientId, actor.id(), details));
    }
}