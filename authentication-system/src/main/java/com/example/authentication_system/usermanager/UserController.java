package com.example.authentication_system.usermanager;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user")
public class UserController {
    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody UserDTO userDTO) {
        return ResponseEntity.ok(userService.register(userDTO));
    }
    @PostMapping("/login")
    public ResponseEntity<Boolean> login(@RequestBody UserLogin userLogin) {
        return ResponseEntity.ok(userService.login(userLogin));
    }
    @PostMapping("/change-password")
    public ResponseEntity<Boolean> update(@RequestBody ChangePasswordRequest changePasswordRequest) {
        return ResponseEntity.ok(userService.changePassword(changePasswordRequest));
    }
    @PostMapping("/forgot-password")
    public ResponseEntity<Boolean> update(@RequestBody ForgotPasswordRequest forgotPasswordRequest) {
        return ResponseEntity.ok(userService.forgetPassword(forgotPasswordRequest));
    }

}
