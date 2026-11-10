package com.example.authentication_system.usermanager;

/**
 * IdentityForge platform roles only. Ordinary users have none (everyone is implicitly a USER and
 * may register their own applications). Client business roles never live here.
 */
public enum PlatformRole {
    PLATFORM_ADMIN,
    SUPPORT_OPERATOR
}
