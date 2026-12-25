package com.hung.wms.identity.auth.service;

import com.hung.wms.identity.auth.dto.request.ChangePasswordRequest;
import com.hung.wms.identity.auth.dto.request.LoginRequest;
import com.hung.wms.identity.auth.dto.request.RegisterRequest;
import com.hung.wms.identity.auth.dto.response.TokenResponse;
import com.hung.wms.identity.user.dto.response.UserResponse;

public interface AuthService {
    UserResponse register(RegisterRequest request);
    TokenResponse login(LoginRequest request);
    void changePassword(String username, ChangePasswordRequest request);
}
