package com.example.authentication_system.clientmanager;

import com.example.authentication_system.shared.PlatformScopes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

/**
 * Creates the first-party "IdentityForge Console" client, the only client allowed the management scope.
 * Without it nobody could obtain a token to call /api/v1/**. It bypasses ClientValidator on purpose,
 * because the management scope is not in the public catalog. Idempotent. Enable with identityforge.console.seed=true.
 */
@Component
@ConditionalOnProperty(name = "identityforge.console.seed", havingValue = "true")
class ConsoleClientSeeder implements ApplicationRunner {

    static final String CLIENT_ID = "identityforge-console";
    private static final Logger log = LoggerFactory.getLogger(ConsoleClientSeeder.class);

    private final JdbcRegisteredClientRepository registered;
    private final ClientMetadataRepository metadata;
    private final Set<String> redirectUris;

    ConsoleClientSeeder(JdbcRegisteredClientRepository registered, ClientMetadataRepository metadata,
                        @Value("${identityforge.console.redirect-uris:https://oauth.pstmn.io/v1/callback}")
                        Set<String> redirectUris) {
        this.registered = registered;
        this.metadata = metadata;
        this.redirectUris = redirectUris;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (metadata.existsById(CLIENT_ID)) return;

        RegisteredClient.Builder b = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId(CLIENT_ID)
                .clientName("IdentityForge Console")
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)      // public client, PKCE
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .scope("openid").scope("profile").scope("email").scope(PlatformScopes.MANAGE)
                .clientSettings(ClientSettings.builder().requireProofKey(true).build())
                .tokenSettings(TokenSettings.builder()
                        .accessTokenTimeToLive(Duration.ofMinutes(10))
                        .refreshTokenTimeToLive(Duration.ofDays(7))
                        .reuseRefreshTokens(false)
                        .build());
        redirectUris.forEach(b::redirectUri);

        if (registered.findByClientId(CLIENT_ID) == null) registered.save(b.build());
        metadata.save(new ClientMetadata(CLIENT_ID, "system", "IdentityForge Console",
                "First-party developer console", null, ClientType.PUBLIC));
        log.info("Seeded first-party client '{}' with redirect URIs {}", CLIENT_ID, redirectUris);
    }
}
