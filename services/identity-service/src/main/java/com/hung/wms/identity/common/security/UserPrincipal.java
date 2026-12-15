package com.hung.wms.identity.common.security;

import java.util.Collection;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

/**
 * Spring's User plus the user id: login (DaoAuthenticationProvider) returns it as the principal,
 * so JwtIssuer can put the id in the token without querying users again.
 */
@Getter
public class UserPrincipal extends User {
    private final String id;

    public UserPrincipal(String id, String username, String password, Collection<? extends GrantedAuthority> authorities) {
        super(username, password, authorities);
        this.id = id;
    }
}
