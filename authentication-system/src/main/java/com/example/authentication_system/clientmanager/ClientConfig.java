package com.example.authentication_system.clientmanager;

package com.identityforge.client;

import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;

@Configuration
@EnableMethodSecurity
class ClientConfig {

    /** Raw repository, used only by ClientService so it can still see disabled clients. */
    @Bean
    JdbcRegisteredClientRepository jdbcRegisteredClientRepository(JdbcTemplate jdbc) {
        return new JdbcRegisteredClientRepository(jdbc);
    }

    /** Primary repository, used by the authorization server endpoints. */
    @Bean
    @Primary
    RegisteredClientRepository activeOnlyRegisteredClientRepository(
            JdbcRegisteredClientRepository delegate, ClientMetadataRepository metadata) {
        return new ActiveOnlyRegisteredClientRepository(delegate, metadata);
    }
}
