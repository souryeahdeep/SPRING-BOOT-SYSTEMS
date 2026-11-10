package com.example.authentication_system.usermanager;

/**
 * Durable account state. Temporary lockout is NOT a status: it is derived from User.lockedUntil.
 * DEACTIVATED = user chose to close/pause the account (user may reactivate).
 * SUSPENDED   = an operator disabled it (only an operator can lift it).
 */
public enum UserStatus {
    PENDING_VERIFICATION,
    ACTIVE,
    SUSPENDED,
    DEACTIVATED
}
