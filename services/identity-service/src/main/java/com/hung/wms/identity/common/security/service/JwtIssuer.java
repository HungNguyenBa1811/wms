package com.hung.wms.identity.common.security.service;

import com.hung.wms.identity.common.security.UserPrincipal;

public interface JwtIssuer {
    String generateToken(UserPrincipal user);
}
