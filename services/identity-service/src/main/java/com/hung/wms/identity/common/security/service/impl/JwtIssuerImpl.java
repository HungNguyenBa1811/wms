package com.hung.wms.identity.common.security.service.impl;

import com.hung.wms.common.security.JwtClaimNames;
import com.hung.wms.identity.common.security.UserPrincipal;
import com.hung.wms.identity.common.security.service.JwtIssuer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

@Service
public class JwtIssuerImpl implements JwtIssuer {
    private static final String ROLE_PREFIX = "ROLE_";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Duration expiration;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    // Claims: sub = username, role (no ROLE_ prefix), uid = users.id.
    // Role and id are in the token so no other service has to query users.
    // Trade-off: a role change in the DB only applies after the user logs in again (token expiry)
    @Override
    public String generateToken(UserPrincipal user) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(user.getUsername())
                .claim(JwtClaimNames.ROLE, extractRole(user))
                .claim(JwtClaimNames.USER_ID, user.getId())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expiration.toMillis()))
                .signWith(signingKey)
                .compact();
    }

    // UserDetailsServiceImpl gives the user exactly one authority: ROLE_<role>
    private String extractRole(UserPrincipal user) {
        return user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith(ROLE_PREFIX))
                .map(authority -> authority.substring(ROLE_PREFIX.length()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("User has no role: " + user.getUsername()));
    }
}
