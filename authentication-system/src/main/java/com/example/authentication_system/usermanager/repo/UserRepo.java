package com.example.authentication_system.usermanager.repo;

import com.example.authentication_system.usermanager.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepo extends JpaRepository<User, Long> {

    /** Expects an already-normalized email: use User.normalizeEmail(...). Roles are fetched eagerly for authentication. */
    @EntityGraph(attributePaths = "roles")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<User> findBySubject(UUID subject);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    // ---- atomic lockout bookkeeping (no read-modify-write race) ----

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update User u set u.failedLoginAttempts = u.failedLoginAttempts + 1 where u.id = :id")
    int incrementFailedAttempts(@Param("id") Long id);

    @Query("select u.failedLoginAttempts from User u where u.id = :id")
    int findFailedAttempts(@Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update User u set u.lockedUntil = :until, u.failedLoginAttempts = 0 where u.id = :id")
    int lockUntil(@Param("id") Long id, @Param("until") Instant until);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update User u set u.failedLoginAttempts = 0, u.lockedUntil = null "
            + "where u.id = :id and (u.failedLoginAttempts <> 0 or u.lockedUntil is not null)")
    int clearFailures(@Param("id") Long id);
}