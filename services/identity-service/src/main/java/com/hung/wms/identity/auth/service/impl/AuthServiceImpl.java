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
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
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
            throw new ResourceDuplicateException("username.exists", request.getUsername());
        if (userService.existsByEmail(request.getEmail()))
            throw new ResourceDuplicateException("email.exists", request.getEmail());

        UserEntity user = userMapper.toEntity(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(DEFAULT_ROLE);
        // A concurrent request can take the name after the checks above
        try {
            return userMapper.toResponse(userService.save(user));
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && violation.getKind() == ConstraintKind.UNIQUE)
                throw new ResourceDuplicateException("account.exists");
            throw ex;
        }
    }

    @Override
    public TokenResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.getUsername(), request.getPassword()));

        UserPrincipal user = (UserPrincipal) authentication.getPrincipal();
        // Checked after the password so that a stranger cannot learn which accounts are locked
        if (user.isLocked())
            throw new AppException(HttpStatus.FORBIDDEN, "account.locked");
        TokenResponse response = new TokenResponse();
        response.setAccessToken(jwtIssuer.generateToken(user));
        return response;
    }

    @Override
    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        UserEntity user = userService.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("user.notFound", username));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword()))
            throw new BadRequestException("currentPassword.incorrect");
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userService.save(user);
    }
}
