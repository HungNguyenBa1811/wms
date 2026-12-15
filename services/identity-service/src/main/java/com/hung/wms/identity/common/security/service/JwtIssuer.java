package com.hung.wms.identity.common.security.service;

import com.hung.wms.identity.common.security.UserPrincipal;

// Only identity-service signs tokens. Every service (and the gateway) verifies them with
// com.hung.wms.common.security.service.JwtService from common-web, using the same jwt.secret
public interface JwtIssuer {
    String generateToken(UserPrincipal user);
}
