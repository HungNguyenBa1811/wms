package com.hung.wms.identity.common.security;

import com.hung.wms.identity.user.entity.UserEntity;
import lombok.Getter;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

@Getter
public class UserPrincipal extends User {
    private final String id;
    private final boolean locked;

    public UserPrincipal(UserEntity user) {
        super(user.getUsername(), user.getPassword(),
                AuthorityUtils.createAuthorityList("ROLE_" + user.getRole().name()));
        this.id = user.getId();
        this.locked = user.isLocked();
    }
}
