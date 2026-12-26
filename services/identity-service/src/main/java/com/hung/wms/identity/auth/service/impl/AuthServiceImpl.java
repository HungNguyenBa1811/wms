package com.hung.wms.identity.auth.service.impl;

import com.hung.wms.identity.auth.dto.request.ChangePasswordRequest;
import com.hung.wms.identity.auth.dto.request.LoginRequest;
import com.hung.wms.identity.auth.dto.request.RegisterRequest;
import com.hung.wms.identity.auth.dto.response.TokenResponse;
import com.hung.wms.identity.auth.service.AuthService;
import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.identity.common.security.UserPrincipal;
import com.hung.wms.identity.common.security.service.JwtIssuer;
import com.hung.wms.identity.user.dto.response.UserResponse;
import com.hung.wms.identity.user.entity.UserEntity;
import com.hung.wms.identity.user.enums.Role;
import com.hung.wms.identity.user.mapper.UserMapper;
import com.hung.wms.identity.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {
    private static final Role DEFAULT_ROLE = Role.STAFF;

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtIssuer jwtIssuer;

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userService.existsByUsername(request.getUsername()))
            throw new ResourceDuplicateException("Username already exists: " + request.getUsername());
        if (userService.existsByEmail(request.getEmail()))
            throw new ResourceDuplicateException("Email already exists: " + request.getEmail());

        UserEntity user = userMapper.toEntity(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(DEFAULT_ROLE);
        return userMapper.toResponse(userService.save(user));
    }

    @Override
    public TokenResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.getUsername(), request.getPassword()));

        UserPrincipal user = (UserPrincipal) authentication.getPrincipal();
        // Checked after the password so that a stranger cannot learn which accounts are locked
        if (user.isLocked())
            throw new AppException(HttpStatus.FORBIDDEN, "This account is locked. Ask an admin to unlock it");
        TokenResponse response = new TokenResponse();
        response.setAccessToken(jwtIssuer.generateToken(user));
        return response;
    }

    @Override
    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        UserEntity user = userService.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword()))
            throw new BadRequestException("Current password is incorrect");
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userService.save(user);
    }
}
