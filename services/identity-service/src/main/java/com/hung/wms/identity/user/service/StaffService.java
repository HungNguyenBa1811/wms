package com.hung.wms.identity.user.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.identity.user.dto.request.LockStaffRequest;
import com.hung.wms.identity.user.dto.request.ResetPasswordRequest;
import com.hung.wms.identity.user.dto.response.UserResponse;
import org.springframework.data.domain.Pageable;

public interface StaffService {
    PageResponse<UserResponse> findAllStaff(Pageable pageable);
    UserResponse lockStaff(String id, LockStaffRequest request);
    void resetPassword(String id, ResetPasswordRequest request);
}
