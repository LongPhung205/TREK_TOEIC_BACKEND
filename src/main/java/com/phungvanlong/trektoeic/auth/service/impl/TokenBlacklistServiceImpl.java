package com.phungvanlong.trektoeic.auth.service.impl;

import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistServiceImpl implements TokenBlacklistService {

    private static final String BLACKLIST_PREFIX = "jwt:blacklist:";
    private static final String REFRESH_PREFIX = "jwt:refresh:";

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public void blacklistAccessToken(String accessToken, long remainingTtlMs) {
        if (remainingTtlMs <= 0) {
            return;
        }
        try {
            String key = BLACKLIST_PREFIX + accessToken;
            redisTemplate.opsForValue().set(key, "revoked", remainingTtlMs, TimeUnit.MILLISECONDS);
            log.info("Blacklisted access token with TTL {} ms", remainingTtlMs);
        } catch (Exception ex) {
            log.error("Failed to blacklist access token in Redis: {}", ex.getMessage());
        }
    }

    @Override
    public boolean isAccessTokenBlacklisted(String accessToken) {
        try {
            String key = BLACKLIST_PREFIX + accessToken;
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception ex) {
            log.warn("Redis check blacklist failed, failing safe: {}", ex.getMessage());
            return false;
        }
    }

    @Override
    public void saveRefreshToken(String email, String refreshToken, long ttlMs) {
        try {
            String key = REFRESH_PREFIX + refreshToken;
            redisTemplate.opsForValue().set(key, email, ttlMs, TimeUnit.MILLISECONDS);
            log.info("Saved refresh token in Redis for email {}", email);
        } catch (Exception ex) {
            log.error("Failed to save refresh token in Redis: {}", ex.getMessage());
        }
    }

    @Override
    public String getRefreshTokenEmail(String refreshToken) {
        try {
            String key = REFRESH_PREFIX + refreshToken;
            Object email = redisTemplate.opsForValue().get(key);
            return email != null ? email.toString() : null;
        } catch (Exception ex) {
            log.error("Failed to retrieve refresh token owner from Redis: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public void deleteRefreshToken(String refreshToken) {
        try {
            String key = REFRESH_PREFIX + refreshToken;
            redisTemplate.delete(key);
            log.info("Deleted refresh token from Redis");
        } catch (Exception ex) {
            log.error("Failed to delete refresh token from Redis: {}", ex.getMessage());
        }
    }
}

