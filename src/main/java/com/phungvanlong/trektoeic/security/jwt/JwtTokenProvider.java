package com.phungvanlong.trektoeic.security.jwt;

import lombok.*;
import lombok.Getter;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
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
    private JwtParser jwtParser;

    @PostConstruct
    public void init() {
        this.signingKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.jwtParser = Jwts.parser()
                .verifyWith(signingKey)
                .build();
    }

    public String generateAccessToken(Long userId, String email, RoleType role, long tokenVersion) {
        return generateAccessToken(userId, email, role, tokenVersion, null);
    }

    public String generateAccessToken(Long userId, String email, RoleType role, long tokenVersion, Long sessionId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + accessTokenExpirationInMs);

        var builder = Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .claim("role", role.name())
                .claim("tokenType", "ACCESS")
                .claim("tokenVersion", tokenVersion)
                .id(UUID.randomUUID().toString());
        if (sessionId != null) {
            builder.claim("sessionId", sessionId);
        }
        return builder.issuedAt(now).expiration(expiryDate).signWith(signingKey).compact();
    }

    public String generateRefreshToken(Long userId, boolean rememberMe) {
        Date now = new Date();
        long ttl = rememberMe ? rememberMeRefreshTokenExpirationInMs : refreshTokenExpirationInMs;
        Date expiryDate = new Date(now.getTime() + ttl);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(userId.toString())
                .claim("tokenType", "REFRESH")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();
    }

    public Claims extractClaims(String token) {
        try {
            return jwtParser.parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Invalid JWT token: {}", ex.getMessage());
            return null;
        }
    }

    public String extractTokenId(String token) {
        Claims claims = extractClaims(token);
        return claims != null ? claims.getId() : null;
    }

    public long getRemainingTtl(String token) {
        Claims claims = extractClaims(token);
        return getRemainingTtl(claims);
    }

    public long getRemainingTtl(Claims claims) {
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

