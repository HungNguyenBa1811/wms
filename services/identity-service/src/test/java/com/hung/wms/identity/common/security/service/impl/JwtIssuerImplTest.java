package com.hung.wms.identity.common.security.service.impl;

import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.common.security.service.impl.JwtServiceImpl;
import com.hung.wms.identity.common.security.UserPrincipal;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.util.ReflectionTestUtils;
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
        jwtIssuer = new JwtIssuerImpl();
        ReflectionTestUtils.setField(jwtIssuer, "secret", SECRET);
        ReflectionTestUtils.setField(jwtIssuer, "expiration", Duration.ofHours(1));
        jwtIssuer.init();

        jwtService = new JwtServiceImpl();
        ReflectionTestUtils.setField(jwtService, "secret", SECRET);
        ReflectionTestUtils.invokeMethod(jwtService, "init");
    }

    @Test
    @DisplayName("token chứa username (subject), role (không có tiền tố ROLE_) và user id, verifier của common-web đọc lại được")
    void tokenCarriesUsernameRoleAndUserId() {
        // given
        UserPrincipal admin = new UserPrincipal("user-1", "admin", "x", AuthorityUtils.createAuthorityList("ROLE_ADMIN"));

        // when
        String token = jwtIssuer.generateToken(admin);

        // then
        assertThat(jwtService.extractUser(token)).isEqualTo(new AuthenticatedUser("user-1", "admin", "ADMIN"));
    }
}
