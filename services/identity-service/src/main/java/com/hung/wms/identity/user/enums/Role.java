package com.hung.wms.identity.user.enums;

import com.hung.wms.common.exception.BadRequestException;

public enum Role {
    ADMIN,
    MANAGER,
    PURCHASING_STAFF,
    WAREHOUSE_STAFF;

    public static Role staffRole(String name) {
        for (Role role : values()) {
            if (role != ADMIN && role.name().equals(name)) return role;
        }
        throw new BadRequestException("staff.invalidRole");
    }
}
