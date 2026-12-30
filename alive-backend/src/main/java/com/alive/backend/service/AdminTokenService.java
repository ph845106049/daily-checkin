package com.alive.backend.service;

import com.alive.backend.common.SecurityConstants;
import com.alive.backend.config.AdminAuthenticationPrincipal;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.admin.AdminUser;
import com.alive.backend.domain.admin.AdminUserRepository;
import com.alive.backend.domain.admin.AdminUserStatus;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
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
    private final JwtParser parser;
    private final SecretKey signingKey;
    private final AdminUserRepository accounts;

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
                .signWith(signingKey)
                .compact();
    }

    public AdminAuthenticationPrincipal parse(String token) {
        Claims claims = parser.parseSignedClaims(token).getPayload();
        String role = claims.get(SecurityConstants.CLAIM_ROLE, String.class);
        if (!SecurityConstants.ROLE_ADMIN.equals(role)) {
            throw new JwtException("Invalid role");
        }
        Long adminId = claims.get(SecurityConstants.CLAIM_ADMIN_ID, Long.class);
        String username = claims.get(SecurityConstants.CLAIM_USERNAME, String.class);
        if (claims.getExpiration() == null || adminId == null || !accounts.existsByIdAndStatus(adminId, AdminUserStatus.ACTIVE)) {
            throw new JwtException("Inactive account");
        }
        String displayName = claims.get(SecurityConstants.CLAIM_DISPLAY_NAME, String.class);
        return new AdminAuthenticationPrincipal(adminId, username, displayName);
    }
}
