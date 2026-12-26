package com.hung.wms.identity.auth.controller;

import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.identity.auth.dto.request.ChangePasswordRequest;
import com.hung.wms.identity.auth.dto.request.LoginRequest;
import com.hung.wms.identity.auth.dto.request.RegisterRequest;
import com.hung.wms.identity.auth.dto.response.TokenResponse;
import com.hung.wms.identity.auth.service.AuthService;
import com.hung.wms.identity.user.dto.response.UserResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        UserResponse result = authService.register(registerRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        TokenResponse result = authService.login(loginRequest);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                               @AuthenticationPrincipal AuthenticatedUser user) {
        authService.changePassword(user.username(), request);
        return ResponseEntity.noContent().build();
    }
}
