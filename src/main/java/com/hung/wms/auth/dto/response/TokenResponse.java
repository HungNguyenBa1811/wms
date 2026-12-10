package com.hung.wms.auth.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TokenResponse {
    private String accessToken;

    // Client sends it back as "Authorization: Bearer <accessToken>"
    private String tokenType = "Bearer";
}
