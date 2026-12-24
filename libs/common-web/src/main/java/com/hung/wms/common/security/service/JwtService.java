package com.hung.wms.common.security.service;

import com.hung.wms.common.security.AuthenticatedUser;

public interface JwtService {
    /** Returns null when the token is valid but lacks the role or uid claim. */
    AuthenticatedUser extractUser(String jwt);
}
