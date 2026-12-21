package com.hung.wms.identity.common.security;

import com.hung.wms.identity.user.entity.UserEntity;
import lombok.Getter;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/**
 * Spring's User plus the user id: login (DaoAuthenticationProvider) returns it as the principal,
 * so JwtIssuer can put the id in the token without querying users again.
 */
@Getter
public class UserPrincipal extends User {
    private final String id;

    public UserPrincipal(UserEntity user) {
        super(user.getUsername(), user.getPassword(),
                AuthorityUtils.createAuthorityList("ROLE_" + user.getRole().name()));
        this.id = user.getId();
    }
}
