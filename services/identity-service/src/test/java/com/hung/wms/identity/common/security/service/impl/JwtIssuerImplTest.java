package com.hung.wms.identity.common.security.service.impl;

import com.hung.wms.common.config.JwtProperties;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.common.security.service.impl.JwtServiceImpl;
import com.hung.wms.identity.common.config.JwtIssuerProperties;
import com.hung.wms.identity.common.security.UserPrincipal;
import com.hung.wms.identity.user.entity.UserEntity;
import com.hung.wms.identity.user.enums.Role;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

// Issuer (identity-service) and verifier (common-web, used by the services and the gateway) must agree on the claims
@DisplayName("JwtIssuerImpl")
class JwtIssuerImplTest {
    // Same dummy key as application-test.yaml, never use it outside tests
    private static final String SECRET =
            "dGVzdC1vbmx5LWp3dC1zZWNyZXQtZm9yLXdtcy11bml0LXRlc3RzLW5vdC1mb3ItcHJvZHVjdGlvbi11c2UhIQ==";

    private JwtIssuerImpl jwtIssuer;
    private JwtServiceImpl jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties jwt = new JwtProperties(SECRET);
        jwtIssuer = new JwtIssuerImpl(jwt, new JwtIssuerProperties(Duration.ofHours(1)));
        jwtService = new JwtServiceImpl(jwt);
    }

    @Test
    @DisplayName("token chứa username (subject), role (không có tiền tố ROLE_) và user id, verifier của common-web đọc lại được")
    void tokenCarriesUsernameRoleAndUserId() {
        // given
        UserEntity user = new UserEntity();
        user.setId("user-1");
        user.setUsername("admin");
        user.setPassword("x");
        user.setRole(Role.ADMIN);
        UserPrincipal admin = new UserPrincipal(user);

        // when
        String token = jwtIssuer.generateToken(admin);

        // then
        assertThat(jwtService.extractUser(token)).isEqualTo(new AuthenticatedUser("user-1", "admin", "ADMIN"));
    }
}
