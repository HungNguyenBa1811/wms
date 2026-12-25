package com.hung.wms.identity.auth.dto.request;

import com.hung.wms.common.validation.MaxBytes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangePasswordRequest {
    @NotBlank(message = "Current password is required")
    private String currentPassword;

    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    @MaxBytes(value = 72, message = "Password must be at most 72 bytes in UTF-8 (72 ASCII characters, fewer if accented)")
    private String newPassword;
}
