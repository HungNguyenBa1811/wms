package com.hung.wms.identity.user.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LockStaffRequest {
    @NotNull(message = "Locked is required")
    private Boolean locked;
}
