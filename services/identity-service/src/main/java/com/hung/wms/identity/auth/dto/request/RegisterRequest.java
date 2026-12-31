package com.hung.wms.identity.auth.dto.request;

import com.hung.wms.common.validation.MaxBytes;
import com.hung.wms.identity.user.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {
    @NotBlank(message = "{username.required}")
    @Size(min = 3, max = 50, message = "{username.length}")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "{username.invalid}")
    private String username;

    @NotBlank(message = "{email.required}")
    @Email(message = "{email.invalid}")
    @Size(max = 255, message = "{email.tooLong}")
    private String email;

    @NotBlank(message = "{password.required}")
    @Size(min = 8, message = "{password.tooShort}")
    @MaxBytes(value = 72, message = "{password.tooLong}")
    private String password;

    // Older clients omit the role when registering staff.
    private String role = Role.WAREHOUSE_STAFF.name();
}
