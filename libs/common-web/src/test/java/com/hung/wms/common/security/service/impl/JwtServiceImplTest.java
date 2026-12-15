package com.hung.wms.common.security.service.impl;

import com.hung.wms.common.security.AuthenticatedUser;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtServiceImpl (verify)")
class JwtServiceImplTest {
    // Dummy key for tests only, never use it outside tests
    private static final String SECRET =
            "dGVzdC1vbmx5LWp3dC1zZWNyZXQtZm9yLXdtcy11bml0LXRlc3RzLW5vdC1mb3ItcHJvZHVjdGlvbi11c2UhIQ==";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET));

    private JwtServiceImpl jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtServiceImpl();
        ReflectionTestUtils.setField(jwtService, "secret", SECRET);
        jwtService.init();
    }

    @Test
    @DisplayName("token đủ claim -> AuthenticatedUser(id, username, role)")
    void validToken() {
        String token = Jwts.builder().subject("staff").claim("role", "STAFF").claim("uid", "user-2")
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KEY).compact();

        assertThat(jwtService.extractUser(token)).isEqualTo(new AuthenticatedUser("user-2", "staff", "STAFF"));
        assertThat(jwtService.extractUser(token).getName()).isEqualTo("staff");
    }

    @Test
    @DisplayName("token cũ thiếu claim role hoặc uid -> null (phải login lại)")
    void tokenWithoutClaims() {
        String noUid = Jwts.builder().subject("staff").claim("role", "STAFF")
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KEY).compact();
        String noRole = Jwts.builder().subject("staff").claim("uid", "user-2")
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KEY).compact();

        assertThat(jwtService.extractUser(noUid)).isNull();
        assertThat(jwtService.extractUser(noRole)).isNull();
    }

    @Test
    @DisplayName("token hết hạn hoặc ký bằng key khác -> JwtException")
    void expiredOrForeignToken() {
        String expired = Jwts.builder().subject("staff").claim("role", "STAFF").claim("uid", "user-2")
                .expiration(new Date(System.currentTimeMillis() - 1_000)).signWith(KEY).compact();
        String foreign = Jwts.builder().subject("staff").claim("role", "STAFF").claim("uid", "user-2")
                .signWith(Jwts.SIG.HS512.key().build()).compact();

        assertThatThrownBy(() -> jwtService.extractUser(expired)).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwtService.extractUser(foreign)).isInstanceOf(JwtException.class);
    }
}
