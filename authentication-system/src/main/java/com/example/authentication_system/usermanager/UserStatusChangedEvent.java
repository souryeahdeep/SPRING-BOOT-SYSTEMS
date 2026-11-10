package com.example.authentication_system.usermanager;

import java.util.UUID;

/** Published when an account's status changes. Other modules react (revoke tokens, flag owned clients...). */
public record UserStatusChangedEvent(UUID subject, UserStatus newStatus) {}
