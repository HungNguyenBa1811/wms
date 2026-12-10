package com.hung.wms.auth.service;

import com.hung.wms.auth.dto.request.LoginRequest;
import com.hung.wms.auth.dto.request.RegisterRequest;
import com.hung.wms.auth.dto.response.TokenResponse;
import com.hung.wms.user.dto.response.UserResponse;

public interface AuthService {
    UserResponse register(RegisterRequest request);
    TokenResponse login(LoginRequest request);
}
