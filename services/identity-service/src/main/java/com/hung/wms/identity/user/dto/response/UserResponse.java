package com.hung.wms.identity.user.dto.response;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserResponse {
    private String id, username, email, role;
    private boolean locked;
    private LocalDateTime createdAt;
}
