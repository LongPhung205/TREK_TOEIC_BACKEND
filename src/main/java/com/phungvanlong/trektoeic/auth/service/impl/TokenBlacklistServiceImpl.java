package com.phungvanlong.trektoeic.auth.service.impl;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistServiceImpl implements TokenBlacklistService {

    private static final String BLACKLIST_PREFIX = "jwt:blacklist:jti:";
    private static final String REFRESH_PREFIX = "jwt:refresh:jti:";
    private static final String ACCOUNT_ACCESS_VERSION_PREFIX = "jwt:account-access-version:";
    private static final String SESSION_ACCESS_REVOKED_PREFIX = "jwt:session-access-revoked:";

    private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public void blacklistAccessToken(String accessTokenJti, long remainingTtlMs) {
        if (remainingTtlMs <= 0) {
            return;
        }
        try {
            String key = BLACKLIST_PREFIX + accessTokenJti;
            redisTemplate.opsForValue().set(key, "revoked", Duration.ofMillis(remainingTtlMs));
            log.info("Blacklisted access token with TTL {} ms", remainingTtlMs);
        } catch (Exception ex) {
            log.error("Failed to blacklist access token in Redis: {}", ex.getMessage());
        }
    }

    @Override
    public boolean isAccessTokenBlacklisted(String accessTokenJti) {
        try {
            String key = BLACKLIST_PREFIX + accessTokenJti;
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception ex) {
            log.warn("Redis check blacklist failed, failing safe: {}", ex.getMessage());
            return false;
        }
    }

    @Override
    public void saveRefreshToken(String email, String refreshTokenJti, long ttlMs) {
        try {
            String key = REFRESH_PREFIX + refreshTokenJti;
            redisTemplate.opsForValue().set(key, email, Duration.ofMillis(ttlMs));
            log.info("Saved refresh token in Redis for email {}", email);
        } catch (Exception ex) {
            log.error("Failed to save refresh token in Redis: {}", ex.getMessage());
        }
    }

    @Override
    public String getRefreshTokenEmail(String refreshTokenJti) {
        try {
            String key = REFRESH_PREFIX + refreshTokenJti;
            Object email = redisTemplate.opsForValue().get(key);
            return email != null ? email.toString() : null;
        } catch (Exception ex) {
            log.error("Failed to retrieve refresh token owner from Redis: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public void deleteRefreshToken(String refreshTokenJti) {
        try {
            String key = REFRESH_PREFIX + refreshTokenJti;
            redisTemplate.delete(key);
            log.info("Deleted refresh token from Redis");
        } catch (Exception ex) {
            log.error("Failed to delete refresh token from Redis: {}", ex.getMessage());
        }
    }

    @Override
    public long getAccountAccessTokenVersion(Long accountId) {
        try {
            String version = stringRedisTemplate.opsForValue().get(ACCOUNT_ACCESS_VERSION_PREFIX + accountId);
            return version == null ? 0 : Long.parseLong(version);
        } catch (Exception ex) {
            log.error("Failed to load access-token version for accountId={}: {}", accountId, ex.getMessage());
            throw new IllegalStateException("Unable to validate account access-token version", ex);
        }
    }

    @Override
    public long incrementAccountAccessTokenVersion(Long accountId) {
        try {
            Long version = stringRedisTemplate.opsForValue().increment(ACCOUNT_ACCESS_VERSION_PREFIX + accountId);
            if (version == null) {
                throw new IllegalStateException("Redis did not return an access-token version");
            }
            return version;
        } catch (Exception ex) {
            log.error("Failed to revoke access tokens for accountId={}: {}", accountId, ex.getMessage());
            throw new IllegalStateException("Unable to revoke account access tokens", ex);
        }
    }

    @Override
    public boolean isAccountAccessTokenVersionCurrent(Long accountId, long tokenVersion) {
        try {
            String currentVersion = stringRedisTemplate.opsForValue().get(ACCOUNT_ACCESS_VERSION_PREFIX + accountId);
            long expectedVersion = currentVersion == null ? 0 : Long.parseLong(currentVersion);
            return tokenVersion == expectedVersion;
        } catch (Exception ex) {
            log.warn("Access-token version check failed for accountId={}, denying request: {}", accountId, ex.getMessage());
            return false;
        }
    }

    @Override
    public void revokeSessionAccess(Long sessionId, long ttlMs) {
        if (sessionId == null || ttlMs <= 0) return;
        try {
            stringRedisTemplate.opsForValue().set(
                    SESSION_ACCESS_REVOKED_PREFIX + sessionId,
                    "revoked",
                    Duration.ofMillis(ttlMs));
        } catch (Exception ex) {
            log.error("Failed to revoke access for sessionId={}: {}", sessionId, ex.getMessage());
            throw new IllegalStateException("Unable to revoke device session", ex);
        }
    }

    @Override
    public boolean isSessionAccessRevoked(Long sessionId) {
        if (sessionId == null) return false;
        try {
            return Boolean.TRUE.equals(stringRedisTemplate.hasKey(SESSION_ACCESS_REVOKED_PREFIX + sessionId));
        } catch (Exception ex) {
            log.warn("Session access revocation check failed for sessionId={}, denying request: {}", sessionId, ex.getMessage());
            return true;
        }
    }
}

