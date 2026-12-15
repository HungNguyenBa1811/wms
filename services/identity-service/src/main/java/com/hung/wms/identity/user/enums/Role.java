package com.hung.wms.identity.user.enums;

// Stored without the ROLE_ prefix: UserDetailsServiceImpl calls .roles(), which adds it
public enum Role {
    ADMIN,
    STAFF
}
