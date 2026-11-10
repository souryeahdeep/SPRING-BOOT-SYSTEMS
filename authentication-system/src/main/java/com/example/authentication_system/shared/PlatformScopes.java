package com.example.authentication_system.shared;


/** Scopes reserved for IdentityForge itself. They are NOT in the public scope catalog, so developers cannot grant them to their own apps. */
public final class PlatformScopes {
    private PlatformScopes() {}

    /** Required to call the management API (/api/v1/**). Only the first-party console client holds it. */
    public static final String MANAGE = "identityforge.manage";
}