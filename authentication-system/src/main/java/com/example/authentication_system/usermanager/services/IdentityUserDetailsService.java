package com.example.authentication_system.usermanager.services;

import com.example.authentication_system.usermanager.models.User;
import com.example.authentication_system.usermanager.repo.UserRepo;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads a user by EMAIL for login, but exposes the immutable SUBJECT as the principal name.
 * So Authentication.getName(), the OIDC `sub` claim and the client owner id are all the subject.
 *
 * Deliberately returns Spring's own User class (not a custom one): the authorization server serializes
 * the principal into oauth2_authorization, and only well-known classes are on its Jackson allow-list.
 */
@Service
class IdentityUserDetailsService implements UserDetailsService {

    private final UserRepo users;

    IdentityUserDetailsService(UserRepo users) { this.users = users; }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User u = users.findByEmail(User.normalizeEmail(email))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));

        List<String> authorities = new ArrayList<>();
        authorities.add("ROLE_USER");
        u.getRoles().forEach(r -> authorities.add("ROLE_" + r.name()));

        return org.springframework.security.core.userdetails.User
                .withUsername(u.getSubject().toString())
                .password(u.getPassword())
                .disabled(!u.isActive())                       // SUSPENDED / DEACTIVATED / PENDING_VERIFICATION
                .accountLocked(u.isLocked(Instant.now()))      // temporary lockout
                .authorities(authorities.toArray(String[]::new))
                .build();
    }
}
