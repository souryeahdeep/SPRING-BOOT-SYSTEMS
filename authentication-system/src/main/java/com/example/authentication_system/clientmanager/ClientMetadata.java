package com.example.authentication_system.clientmanager;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "client_metadata")
@Getter
@Setter
public class ClientMetadata {

    @Id
    @Column(name = "client_id")
    private String clientId;
    private String ownerId;
    private String name;
    private String description;
    private String logoUrl;
    @Enumerated(EnumType.STRING)
    private ClientType clientType;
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


}
