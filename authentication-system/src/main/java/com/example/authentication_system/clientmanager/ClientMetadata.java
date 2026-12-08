package com.example.authentication_system.clientmanager;
import jakarta.persistence.*;
import org.springframework.web.service.registry.HttpServiceGroup;

import java.time.Instant;

@Entity
@Table(name = "client_metadata")
public class ClientMetadata {

    @Id
    @Column(name = "client_id")
    private String clientId;
    private String ownerId;
    private String name;
    private String description;
    private String logoUrl;
    @Enumerated(EnumType.STRING)
    private HttpServiceGroup.ClientType clientType;
    @Enumerated(EnumType.STRING)
    private ClientStatus status;
    private String disabledReason;
    private Instant createdAt;
    private Instant updatedAt;

    protected ClientMetadata() {}

    public ClientMetadata(String clientId, String ownerId, String name, String description,
                          String logoUrl, ClientType clientType) {
        this.clientId = clientId;
        this.ownerId = ownerId;
        this.name = name;
        this.description = description;
        this.logoUrl = logoUrl;
        this.clientType = clientType;
        this.status = ClientStatus.ACTIVE;
        this.createdAt = this.updatedAt = Instant.now();
    }

    public void updateDetails(String name, String description, String logoUrl) {
        if (name != null) this.name = name;
        if (description != null) this.description = description;
        if (logoUrl != null) this.logoUrl = logoUrl;
        touch();
    }

    public void disable(String reason) {
        this.status = ClientStatus.DISABLED;
        this.disabledReason = reason;
        touch();
    }

    public void touch() { this.updatedAt = Instant.now(); }

    public String getClientId() { return clientId; }
    public String getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getLogoUrl() { return logoUrl; }
    public ClientType getClientType() { return clientType; }
    public ClientStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
