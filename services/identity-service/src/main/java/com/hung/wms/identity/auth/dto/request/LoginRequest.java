package com.hung.wms.identity.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

// Presence only: accounts created before a rule change must still be able to log in
@Getter
@Setter
public class LoginRequest {
    @NotBlank(message = "{username.required}")
    private String username;

    @NotBlank(message = "{password.required}")
    private String password;
}
