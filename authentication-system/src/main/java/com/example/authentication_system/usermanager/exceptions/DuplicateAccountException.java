package com.example.authentication_system.usermanager.exceptions;

public class DuplicateAccountException extends RuntimeException {
    public DuplicateAccountException() {
        super("Email or username is already in use.");
    }
}
