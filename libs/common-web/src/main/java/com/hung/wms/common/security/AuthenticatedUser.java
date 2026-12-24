package com.hung.wms.common.security;

import org.springframework.security.core.AuthenticatedPrincipal;

public record AuthenticatedUser(String id, String username, String role) implements AuthenticatedPrincipal {
    @Override
    public String getName() {
        return username;
    }
}
