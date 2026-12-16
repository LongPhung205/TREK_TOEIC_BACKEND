package com.phungvanlong.trektoeic.security.jwt;

import com.phungvanlong.trektoeic.account.enums.RoleType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

/**
 * Token provider implementing JJWT 0.12.6 specifications with Access/Refresh distinction
 * and remaining TTL extraction for blacklist operations.
 */
@Slf4j
@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Getter
    @Value("${jwt.access-token-expiration:900000}") // 15 mins
    private long accessTokenExpirationInMs;

    @Getter
    @Value("${jwt.refresh-token-expiration:604800000}") // 7 days
    private long refreshTokenExpirationInMs;

    @Getter
    @Value("${jwt.remember-me-refresh-token-expiration:2592000000}") // 30 days
    private long rememberMeRefreshTokenExpirationInMs;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {
        this.signingKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(Long userId, String email, RoleType role, long tokenVersion) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + accessTokenExpirationInMs);

        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("email", email)
                .claim("role", role.name())
                .claim("tokenType", "ACCESS")
                .claim("tokenVersion", tokenVersion)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();
    }

    public String generateRefreshToken(String email, boolean rememberMe) {
        Date now = new Date();
        long ttl = rememberMe ? rememberMeRefreshTokenExpirationInMs : refreshTokenExpirationInMs;
        Date expiryDate = new Date(now.getTime() + ttl);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(email)
                .claim("tokenType", "REFRESH")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();
    }

    public Claims extractClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Invalid JWT token: {}", ex.getMessage());
            return null;
        }
    }

    public long getRemainingTtl(String token) {
        Claims claims = extractClaims(token);
        if (claims == null || claims.getExpiration() == null) {
            return 0;
        }
        long diff = claims.getExpiration().getTime() - System.currentTimeMillis();
        return Math.max(0, diff);
    }

    public boolean validateToken(String token) {
        return extractClaims(token) != null;
    }
}

