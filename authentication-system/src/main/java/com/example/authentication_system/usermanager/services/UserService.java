package com.example.authentication_system.usermanager.services;

import com.example.authentication_system.usermanager.models.User;
import com.example.authentication_system.usermanager.dtos.UserDTO;
import com.example.authentication_system.usermanager.dtos.UserLogin;
import com.example.authentication_system.usermanager.repo.UserRepo;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class UserService {
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepo userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public String register(UserDTO userDTO) {
        // Implementation for registering a new user
        User user = new User();
        user.setEmail(userDTO.email());
        user.setPassword(passwordEncoder.encode(userDTO.password()));
        user.setUsername(userDTO.username());
        user.setCreatedAt(LocalDateTime.now());
        try {
            userRepo.save(user);
        } catch (Exception e) {
            return e.getMessage();
        }
        return "User registered successfully";
    }

    @Transactional
    public boolean login(UserLogin userLogin) {
        Optional<User> user = userRepo.findByEmail(userLogin.email());
        return user.filter(value -> passwordEncoder.matches(userLogin.password(), value.getPassword())).isPresent();
    }
    @Transactional
    public boolean active(UserLogin userLogin) {
        User user = authenticate(userLogin);

        if (user.isActive()) {
            return false; // already active, nothing to do
        }
        user.setActive(true);
        user.setDeactivatedAt(null);
        userRepo.save(user);
        return true;
    }

    @Transactional
    public boolean deactive(UserLogin userLogin) {
        User user = authenticate(userLogin);

        if (!user.isActive()) {
            return false; // already deactivated
        }
        user.setActive(false);
        user.setDeactivatedAt(LocalDateTime.now());
        userRepo.save(user);
        return true;
    }
    private User authenticate(UserLogin userLogin) {
        User user = userRepo.findByEmail(userLogin.email())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        if (!passwordEncoder.matches(userLogin.password(), user.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        return user;
    }
}
