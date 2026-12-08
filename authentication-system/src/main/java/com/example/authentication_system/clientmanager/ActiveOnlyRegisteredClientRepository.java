package com.example.authentication_system.clientmanager;

import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;

/**
 * What the authorization server sees. SAS has no "disabled" flag, so this decorator hides
 * clients that are not ACTIVE in client_metadata (fail closed if no metadata row exists).
 */
class ActiveOnlyRegisteredClientRepository implements RegisteredClientRepository {

    private final RegisteredClientRepository delegate;
    private final ClientMetadataRepository metadata;

    ActiveOnlyRegisteredClientRepository(RegisteredClientRepository delegate, ClientMetadataRepository metadata) {
        this.delegate = delegate;
        this.metadata = metadata;
    }

    @Override public void save(RegisteredClient c) { delegate.save(c); }

    @Override public RegisteredClient findById(String id) { return activeOrNull(delegate.findById(id)); }

    @Override public RegisteredClient findByClientId(String clientId) {
        return activeOrNull(delegate.findByClientId(clientId));
    }

    private RegisteredClient activeOrNull(RegisteredClient rc) {
        if (rc == null) return null;
        return metadata.findById(rc.getClientId())
                .filter(m -> m.getStatus() == ClientStatus.ACTIVE)
                .map(m -> rc).orElse(null);
    }
}
