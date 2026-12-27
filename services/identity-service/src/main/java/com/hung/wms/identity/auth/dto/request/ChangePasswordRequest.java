package com.hung.wms.identity.auth.dto.request;

import com.hung.wms.common.validation.MaxBytes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangePasswordRequest {
    @NotBlank(message = "{currentPassword.required}")
    private String currentPassword;

    @NotBlank(message = "{newPassword.required}")
    @Size(min = 8, message = "{password.tooShort}")
    @MaxBytes(value = 72, message = "{password.tooLong}")
    private String newPassword;
}
