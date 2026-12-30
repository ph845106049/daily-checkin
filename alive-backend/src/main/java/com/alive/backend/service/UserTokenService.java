package com.alive.backend.service;

import com.alive.backend.common.SecurityConstants;
import com.alive.backend.config.UserAuthenticationPrincipal;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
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
public class UserTokenService {

    private final Clock clock;
    private final JwtParser parser;
    private final SecretKey signingKey;
    private final UserAccountRepository accounts;

    public String generateToken(UserAccount userAccount) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(7, ChronoUnit.DAYS);
        return Jwts.builder()
                .subject(String.valueOf(userAccount.getId()))
                .claim(SecurityConstants.CLAIM_USER_ID, userAccount.getId())
                .claim(SecurityConstants.CLAIM_DISPLAY_NAME, userAccount.getDisplayName())
                .claim(SecurityConstants.CLAIM_ROLE, SecurityConstants.ROLE_USER)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public UserAuthenticationPrincipal parse(String token) {
        Claims claims = parser.parseSignedClaims(token).getPayload();
        String role = claims.get(SecurityConstants.CLAIM_ROLE, String.class);
        if (!SecurityConstants.ROLE_USER.equals(role)) {
            throw new JwtException("Invalid role");
        }
        Long userId = claims.get(SecurityConstants.CLAIM_USER_ID, Long.class);
        if (claims.getExpiration() == null || userId == null || !accounts.existsByIdAndStatus(userId, UserStatus.ACTIVE)) {
            throw new JwtException("Inactive account");
        }
        String displayName = claims.get(SecurityConstants.CLAIM_DISPLAY_NAME, String.class);
        return new UserAuthenticationPrincipal(userId, displayName);
    }
}
