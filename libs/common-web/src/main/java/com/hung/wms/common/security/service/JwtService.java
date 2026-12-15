package com.hung.wms.common.security.service;

import com.hung.wms.common.security.AuthenticatedUser;

/**
 * Verifies a JWT signed by identity-service (same HS512 secret, jwt.secret) and reads the user from its claims.
 * Signing lives only in identity-service.
 */
public interface JwtService {
    /**
     * @return the user from the claims, or null when the token is valid but lacks a claim
     *         (issued before the role / uid claims existed: the user has to log in again)
     * @throws io.jsonwebtoken.JwtException bad signature, expired, malformed
     */
    AuthenticatedUser extractUser(String jwt);
}
