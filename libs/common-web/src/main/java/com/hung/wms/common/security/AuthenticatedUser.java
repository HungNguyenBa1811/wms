package com.hung.wms.common.security;

import org.springframework.security.core.AuthenticatedPrincipal;

/**
 * The logged-in user as read from the signed JWT (identity-service signs it), no query to users.
 * Set as the principal by JwtAuthenticationFilter. getName() is the username, so Authentication.getName(),
 * Principal.getName() and JPA auditing (SecurityAuditorAware) still see the username.
 * Services other than identity keep only id / username of a user (no FK to users, which lives in wms_identity).
 */
public record AuthenticatedUser(String id, String username, String role) implements AuthenticatedPrincipal {
    @Override
    public String getName() {
        return username;
    }
}
