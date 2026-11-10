package com.example.authentication_system.clientmanager;
import org.junit.jupiter.api.Test;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ClientValidatorTest {

    private final ClientValidator v = new ClientValidator(Set.of("openid", "profile", "email"));
    private static final Set<String> CODE = Set.of("authorization_code", "refresh_token");

    private void pub(Set<String> grants, Set<String> redirects, Set<String> scopes) {
        v.validate(ClientType.PUBLIC, grants, Set.of("none"), redirects, Set.of(), scopes, null);
    }

    @Test void acceptsValidPublicClient() {
        assertDoesNotThrow(() -> pub(CODE, Set.of("https://shop.example.com/callback"), Set.of("openid")));
    }

    @Test void rejectsPasswordGrant() {
        assertThrows(IllegalArgumentException.class,
                () -> pub(Set.of("password"), Set.of(), Set.of("openid")));
    }

    @Test void rejectsWildcardAndFragmentAndPlainHttp() {
        for (String u : new String[]{"https://*.example.com/cb", "https://a.com/cb#x", "http://a.com/cb"})
            assertThrows(IllegalArgumentException.class, () -> pub(CODE, Set.of(u), Set.of("openid")), u);
    }

    @Test void allowsHttpLoopback() {
        assertDoesNotThrow(() -> pub(CODE, Set.of("http://localhost:3000/cb"), Set.of("openid")));
    }

    @Test void requiresRedirectForAuthCode() {
        assertThrows(IllegalArgumentException.class, () -> pub(CODE, Set.of(), Set.of("openid")));
    }

    @Test void rejectsScopeOutsideCatalog() {
        assertThrows(IllegalArgumentException.class,
                () -> pub(CODE, Set.of("https://a.com/cb"), Set.of("admin")));
    }

    @Test void publicClientCannotUseClientCredentials() {
        assertThrows(IllegalArgumentException.class, () -> v.validate(ClientType.PUBLIC,
                Set.of("client_credentials"), Set.of("none"), Set.of(), Set.of(), Set.of("openid"), null));
    }

    @Test void confidentialClientNeedsSecretAuthMethod() {
        assertThrows(IllegalArgumentException.class, () -> v.validate(ClientType.CONFIDENTIAL,
                CODE, Set.of("none"), Set.of("https://a.com/cb"), Set.of(), Set.of("openid"), null));
    }
}
