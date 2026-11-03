package com.phungvanlong.trektoeic.auth.service;

import com.phungvanlong.trektoeic.auth.service.impl.TokenBlacklistServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    private TokenBlacklistService tokenBlacklistService;

    @BeforeEach
    void setUp() {
        tokenBlacklistService = new TokenBlacklistServiceImpl(redisTemplate);
    }

    @Test
    void blacklistAccessToken_ShouldStoreInRedisWithTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        tokenBlacklistService.blacklistAccessToken("token123", 5000L);

        verify(valueOperations).set("jwt:blacklist:token123", "revoked", 5000L, TimeUnit.MILLISECONDS);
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
        when(valueOperations.get("jwt:refresh:refresh123")).thenReturn("user@example.com");

        tokenBlacklistService.saveRefreshToken("user@example.com", "refresh123", 604800000L);
        verify(valueOperations).set("jwt:refresh:refresh123", "user@example.com", 604800000L, TimeUnit.MILLISECONDS);

        String email = tokenBlacklistService.getRefreshTokenEmail("refresh123");
        assertEquals("user@example.com", email);
    }

    @Test
    void deleteRefreshToken_ShouldDeleteFromRedis() {
        tokenBlacklistService.deleteRefreshToken("refresh123");

        verify(redisTemplate).delete("jwt:refresh:refresh123");
    }
}

