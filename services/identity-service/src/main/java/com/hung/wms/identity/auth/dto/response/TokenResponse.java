package com.hung.wms.identity.auth.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TokenResponse {
    private String accessToken;

    private String tokenType = "Bearer";
}
