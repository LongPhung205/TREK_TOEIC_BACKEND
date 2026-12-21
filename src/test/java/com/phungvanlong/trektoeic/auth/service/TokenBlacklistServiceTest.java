package com.phungvanlong.trektoeic.auth.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.auth.service.impl.TokenBlacklistServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    private TokenBlacklistService tokenBlacklistService;

    @BeforeEach
    void setUp() {
        tokenBlacklistService = new TokenBlacklistServiceImpl(redisTemplate, stringRedisTemplate);
    }

    @Test
    void blacklistAccessToken_ShouldStoreInRedisWithTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        tokenBlacklistService.blacklistAccessToken("token123", 5000L);

        verify(valueOperations).set("jwt:blacklist:token123", "revoked", Duration.ofMillis(5000L));
    }

    @Test
    void isAccessTokenBlacklisted_WhenKeyExists_ShouldReturnTrue() {
        when(redisTemplate.hasKey("jwt:blacklist:token123")).thenReturn(true);

        boolean result = tokenBlacklistService.isAccessTokenBlacklisted("token123");

        assertTrue(result);
    }

    @Test
    void isAccessTokenBlacklisted_WhenRedisThrowsException_ShouldReturnFalseFailSafe() {
        when(redisTemplate.hasKey(anyString())).thenThrow(new RuntimeException("Redis connection refused"));

        boolean result = tokenBlacklistService.isAccessTokenBlacklisted("token123");

        assertFalse(result);
    }

    @Test
    void saveAndGetRefreshToken_ShouldWorkCorrectly() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("jwt:refresh:jti:refresh123")).thenReturn("user@example.com");

        tokenBlacklistService.saveRefreshToken("user@example.com", "refresh123", 604800000L);
        verify(valueOperations).set("jwt:refresh:jti:refresh123", "user@example.com", Duration.ofMillis(604800000L));

        String email = tokenBlacklistService.getRefreshTokenEmail("refresh123");
        assertEquals("user@example.com", email);
    }

    @Test
    void deleteRefreshToken_ShouldDeleteFromRedis() {
        tokenBlacklistService.deleteRefreshToken("refresh123");

        verify(redisTemplate).delete("jwt:refresh:jti:refresh123");
    }
}

