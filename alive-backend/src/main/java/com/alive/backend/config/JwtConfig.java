package com.alive.backend.config;

import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JwtConfig {

    @Bean
    SecretKey signingKey(AliveProperties properties) {
        return Keys.hmacShaKeyFor(properties.getSecurity().getJwtSecret().getBytes(StandardCharsets.UTF_8));
    }

    @Bean
    JwtParser jwtParser(SecretKey signingKey, Clock clock) {
        return Jwts.parser().verifyWith(signingKey).clock(() -> Date.from(clock.instant())).build();
    }
}
