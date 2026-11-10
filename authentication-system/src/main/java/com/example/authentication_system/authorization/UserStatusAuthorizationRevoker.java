package com.example.authentication_system.authorization;

import com.example.authentication_system.usermanager.UserStatus;
import com.example.authentication_system.usermanager.UserStatusChangedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * When an account is suspended or deactivated, drop its stored authorizations so refresh tokens stop working.
 * Runs inside the publishing transaction (plain @EventListener), so it commits or rolls back with the status change.
 * Already-issued access tokens stay valid until they expire (10 minutes by default).
 */
@Component
class UserStatusAuthorizationRevoker {

    private final JdbcTemplate jdbc;

    UserStatusAuthorizationRevoker(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @EventListener
    void onStatusChanged(UserStatusChangedEvent event) {
        if (event.newStatus() == UserStatus.ACTIVE) return;
        jdbc.update("delete from oauth2_authorization where principal_name = ?", event.subject().toString());
    }
}