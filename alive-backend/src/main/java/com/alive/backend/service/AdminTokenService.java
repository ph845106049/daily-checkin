package com.alive.backend.service;

import com.alive.backend.common.SecurityConstants;
import com.alive.backend.config.AdminAuthenticationPrincipal;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.admin.AdminUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminTokenService {

    private final AliveProperties aliveProperties;
    private final Clock clock;

    public String generateToken(AdminUser adminUser) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(aliveProperties.getSecurity().getAdminTokenExpireMinutes(), ChronoUnit.MINUTES);
        return Jwts.builder()
                .subject(adminUser.getUsername())
                .claim(SecurityConstants.CLAIM_ADMIN_ID, adminUser.getId())
                .claim(SecurityConstants.CLAIM_USERNAME, adminUser.getUsername())
                .claim(SecurityConstants.CLAIM_DISPLAY_NAME, adminUser.getDisplayName())
                .claim(SecurityConstants.CLAIM_ROLE, SecurityConstants.ROLE_ADMIN)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey())
                .compact();
    }

    public AdminAuthenticationPrincipal parse(String token) {
        Claims claims = Jwts.parser().verifyWith(secretKey()).build().parseSignedClaims(token).getPayload();
        String role = claims.get(SecurityConstants.CLAIM_ROLE, String.class);
        if (!SecurityConstants.ROLE_ADMIN.equals(role)) {
            throw new JwtException("Invalid role");
        }
        Long adminId = claims.get(SecurityConstants.CLAIM_ADMIN_ID, Long.class);
        String username = claims.get(SecurityConstants.CLAIM_USERNAME, String.class);
        String displayName = claims.get(SecurityConstants.CLAIM_DISPLAY_NAME, String.class);
        return new AdminAuthenticationPrincipal(adminId, username, displayName);
    }

    private SecretKey secretKey() {
        byte[] raw = aliveProperties.getSecurity().getJwtSecret().getBytes(StandardCharsets.UTF_8);
        if (raw.length >= 32) {
            return Keys.hmacShaKeyFor(raw);
        }
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(aliveProperties.getSecurity().getJwtSecret()));
    }
}
