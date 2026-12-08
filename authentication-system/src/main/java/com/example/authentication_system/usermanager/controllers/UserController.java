package com.example.authentication_system.usermanager.controllers;

import com.example.authentication_system.usermanager.AccountLockedException;
import com.example.authentication_system.usermanager.dtos.UserDTO;
import com.example.authentication_system.usermanager.dtos.UserLogin;
import com.example.authentication_system.usermanager.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {
    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody UserDTO userDTO) {
        return ResponseEntity.ok(userService.register(userDTO));
    }


    @ExceptionHandler(AccountLockedException.class)
    public ResponseEntity<String> handleLocked(AccountLockedException ex) {
        return ResponseEntity.status(HttpStatus.LOCKED).body(ex.getMessage()); // 423
    }
    @PostMapping("/active")
    public ResponseEntity<Boolean> active(@RequestBody UserLogin userLogin) {
        return ResponseEntity.ok(userService.active(userLogin));
    }
    @PostMapping("/deactive")
    public ResponseEntity<Boolean> deactive(@RequestBody UserLogin userLogin) {
        return ResponseEntity.ok(userService.deactive(userLogin));
    }



}
