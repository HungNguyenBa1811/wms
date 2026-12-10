package com.hung.wms.auth.service.impl;

import com.hung.wms.auth.dto.request.LoginRequest;
import com.hung.wms.auth.dto.request.RegisterRequest;
import com.hung.wms.auth.dto.response.TokenResponse;
import com.hung.wms.auth.service.AuthService;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.common.security.service.JwtService;
import com.hung.wms.user.dto.response.UserResponse;
import com.hung.wms.user.entity.UserEntity;
import com.hung.wms.user.enums.Role;
import com.hung.wms.user.mapper.UserMapper;
import com.hung.wms.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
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
    private JwtService jwtService;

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

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        TokenResponse response = new TokenResponse();
        response.setAccessToken(jwtService.generateToken(userDetails));
        return response;
    }
}
