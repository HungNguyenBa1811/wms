package com.hung.wms.identity.user.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ChangeRoleRequest(@NotBlank(message = "{staff.invalidRole}") String role) {
}
