package com.identityforge.client;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClientMetadataRepository extends JpaRepository<ClientMetadata, String> {
    List<ClientMetadata> findByOwnerId(String ownerId);
}
