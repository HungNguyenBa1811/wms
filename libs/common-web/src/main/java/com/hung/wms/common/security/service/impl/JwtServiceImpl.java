package com.hung.wms.common.security.service.impl;

import com.hung.wms.common.config.JwtProperties;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.common.security.JwtClaimNames;
import com.hung.wms.common.security.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

@Service
public class JwtServiceImpl implements JwtService {
    private final JwtParser parser;

    public JwtServiceImpl(JwtProperties properties) {
        parser = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()))).build();
    }

    @Override
    public AuthenticatedUser extractUser(String jwt) {
        // Verifies signature and expiry; throws JwtException on any problem
        Claims claims = parser.parseSignedClaims(jwt).getPayload();
        String username = claims.getSubject();
        String role = claims.get(JwtClaimNames.ROLE, String.class);
        String userId = claims.get(JwtClaimNames.USER_ID, String.class);
        if (username == null || role == null || userId == null)
            return null;
        return new AuthenticatedUser(userId, username, role);
    }
}
