package com.example.authentication_system.usermanager.services;

import com.example.authentication_system.usermanager.models.User;
import com.example.authentication_system.usermanager.dtos.UserDTO;
import com.example.authentication_system.usermanager.dtos.UserLogin;
import com.example.authentication_system.usermanager.repo.UserRepo;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class UserService {
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public UserService(UserRepo userRepo, PasswordEncoder passwordEncoder, EmailService emailService) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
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


}
