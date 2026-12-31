package com.hung.wms.identity.user.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.identity.user.dto.request.ChangeRoleRequest;
import com.hung.wms.identity.user.dto.request.LockStaffRequest;
import com.hung.wms.identity.user.dto.request.ResetPasswordRequest;
import com.hung.wms.identity.user.dto.response.UserResponse;
import com.hung.wms.identity.user.entity.UserEntity;
import com.hung.wms.identity.user.enums.Role;
import com.hung.wms.identity.user.mapper.UserMapper;
import com.hung.wms.identity.user.repository.UserRepository;
import com.hung.wms.identity.user.service.StaffService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffServiceImpl implements StaffService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> findAllStaff(String role, Pageable pageable) {
        var staff = role == null
                ? userRepository.findAllByRoleNot(Role.ADMIN, pageable)
                : userRepository.findAllByRole(Role.staffRole(role), pageable);
        return new PageResponse<>(staff.map(userMapper::toResponse));
    }

    @Override
    @Transactional
    public UserResponse changeRole(String id, ChangeRoleRequest request) {
        UserEntity staff = findStaff(id);
        staff.setRole(Role.staffRole(request.role()));
        return userMapper.toResponse(userRepository.save(staff));
    }

    @Override
    @Transactional
    public UserResponse lockStaff(String id, LockStaffRequest request) {
        UserEntity staff = findStaff(id);
        staff.setLocked(request.getLocked());
        return userMapper.toResponse(userRepository.save(staff));
    }

    @Override
    @Transactional
    public void resetPassword(String id, ResetPasswordRequest request) {
        UserEntity staff = findStaff(id);
        staff.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(staff);
    }

    // An admin account counts as not found, so admins cannot lock each other out
    private UserEntity findStaff(String id) {
        return userRepository.findById(id)
                .filter(user -> user.getRole() != Role.ADMIN)
                .orElseThrow(() -> new ResourceNotFoundException("staff.notFound", id));
    }
}
