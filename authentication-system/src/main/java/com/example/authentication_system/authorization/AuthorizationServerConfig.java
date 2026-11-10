package com.example.authentication_system.authorization;

import com.example.authentication_system.shared.PlatformScopes;
import com.example.authentication_system.usermanager.UserDirectory;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Configuration
class AuthorizationServerConfig {

    /**
     * DEV ONLY: a new key pair on every start, so every token is invalid after a restart.
     * Milestone 8 replaces this with keys from a secret store plus rotation.
     */
    @Bean
    KeyPair rsaKeyPair() {
        try {
            KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            return gen.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Bean
    JWKSource<SecurityContext> jwkSource(KeyPair keyPair) {
        RSAKey key = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey(keyPair.getPrivate())
                .keyID(UUID.randomUUID().toString())
                .build();
        return new ImmutableJWKSet<>(new JWKSet(key));
    }

    /** Validates signature, expiry and issuer. TODO: audience validation. */
    @Bean
    JwtDecoder jwtDecoder(KeyPair keyPair, AuthorizationServerSettings settings) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) keyPair.getPublic()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(settings.getIssuer()));
        return decoder;
    }

    @Bean
    AuthorizationServerSettings authorizationServerSettings(
            @Value("${identityforge.issuer:http://localhost:8080}") String issuer) {
        return AuthorizationServerSettings.builder().issuer(issuer).build();
    }

    /** Persists authorizations, tokens and refresh tokens in oauth2_authorization (needs migration V102). */
    @Bean
    OAuth2AuthorizationService authorizationService(JdbcTemplate jdbc, RegisteredClientRepository clients) {
        return new JdbcOAuth2AuthorizationService(jdbc, clients);
    }

    /**
     * Keeps tokens minimal:
     *  - access token gets a `roles` claim ONLY when it carries the management scope;
     *  - ID token gets email / preferred_username only if the matching scope was granted.
     */
    @Bean
    OAuth2TokenCustomizer<JwtEncodingContext> tokenCustomizer(UserDirectory directory) {
        return context -> {
            String type = context.getTokenType().getValue();
            Authentication principal = context.getPrincipal();
            Set<String> scopes = context.getAuthorizedScopes();

            if (OAuth2TokenType.ACCESS_TOKEN.getValue().equals(type) && scopes.contains(PlatformScopes.MANAGE)) {
                Set<String> roles = principal.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .filter(a -> a.startsWith("ROLE_"))
                        .map(a -> a.substring("ROLE_".length()))
                        .collect(Collectors.toSet());
                context.getClaims().claim("roles", roles);
            }

            if (OidcParameterNames.ID_TOKEN.equals(type)) {
                directory.findBySubject(principal.getName()).ifPresent(p -> {
                    if (scopes.contains("email")) {
                        context.getClaims().claim("email", p.email()).claim("email_verified", p.emailVerified());
                    }
                    if (scopes.contains("profile")) {
                        context.getClaims().claim("preferred_username", p.username());
                    }
                });
            }
        };
    }
}