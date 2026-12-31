package com.hung.wms.identity.user.controller;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.identity.user.dto.request.ChangeRoleRequest;
import com.hung.wms.identity.user.dto.request.LockStaffRequest;
import com.hung.wms.identity.user.dto.request.ResetPasswordRequest;
import com.hung.wms.identity.user.dto.response.UserResponse;
import com.hung.wms.identity.user.service.StaffService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/staff")
public class StaffController {
    @Autowired
    private StaffService staffService;

    @GetMapping
    public ResponseEntity<PageResponse<UserResponse>> getStaff(
            @RequestParam(required = false) String role,
            @PageableDefault(size = 20, sort = "username") Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(staffService.findAllStaff(role, pageable));
    }

    @PutMapping("/{id}/role")
    public ResponseEntity<UserResponse> changeRole(@PathVariable String id, @Valid @RequestBody ChangeRoleRequest request) {
        return ResponseEntity.ok(staffService.changeRole(id, request));
    }

    @PutMapping("/{id}/lock")
    public ResponseEntity<UserResponse> lockStaff(@PathVariable String id, @Valid @RequestBody LockStaffRequest request) {
        return ResponseEntity.status(HttpStatus.OK).body(staffService.lockStaff(id, request));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> resetPassword(@PathVariable String id, @Valid @RequestBody ResetPasswordRequest request) {
        staffService.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }
}
