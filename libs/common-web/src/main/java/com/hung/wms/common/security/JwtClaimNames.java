package com.hung.wms.common.security;

/**
 * Claim names shared by the token issuer (identity-service) and every service that verifies the token.
 * Subject (sub) is the username.
 */
public final class JwtClaimNames {
    /** Role name without the ROLE_ prefix: ADMIN / STAFF. */
    public static final String ROLE = "role";
    /** User id (users.id in wms_identity), stored by other services instead of a FK to users. */
    public static final String USER_ID = "uid";

    private JwtClaimNames() {
    }
}
