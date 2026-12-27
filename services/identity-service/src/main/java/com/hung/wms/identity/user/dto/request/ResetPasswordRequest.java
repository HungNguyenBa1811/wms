package com.hung.wms.identity.user.dto.request;

import com.hung.wms.common.validation.MaxBytes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordRequest {
    @NotBlank(message = "{newPassword.required}")
    @Size(min = 8, message = "{password.tooShort}")
    @MaxBytes(value = 72, message = "{password.tooLong}")
    private String newPassword;
}
