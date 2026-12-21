package com.phungvanlong.trektoeic.auth.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.auth.service.impl.OtpServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    private ObjectMapper objectMapper;
    private OtpService otpService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        otpService = new OtpServiceImpl(redisTemplate, objectMapper);
    }

    @Test
    void generateOtp_ShouldGenerate6DigitCodeAndStoreWithCooldown() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        String otp = otpService.generateOtp("student@example.com");

        assertNotNull(otp);
        assertEquals(6, otp.length());
        assertTrue(otp.matches("^\\d{6}$"));

        verify(valueOperations).set(eq("otp:register:student@example.com"), eq(otp), eq(Duration.ofSeconds(300L)));
        verify(valueOperations).set(eq("otp_cooldown:student@example.com"), eq("ACTIVE"), eq(Duration.ofSeconds(60L)));
    }

    @Test
    void canResendOtp_WhenCooldownActive_ShouldReturnFalse() {
        when(redisTemplate.hasKey("otp_cooldown:student@example.com")).thenReturn(true);

        boolean canResend = otpService.canResendOtp("student@example.com");

        assertFalse(canResend);
    }

    @Test
    void canResendOtp_WhenCooldownExpired_ShouldReturnTrue() {
        when(redisTemplate.hasKey("otp_cooldown:student@example.com")).thenReturn(false);

        boolean canResend = otpService.canResendOtp("student@example.com");

        assertTrue(canResend);
    }

    @Test
    void verifyOtp_WhenMatches_ShouldDeleteAndReturnTrue() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("otp:register:student@example.com")).thenReturn("654321");

        boolean result = otpService.verifyOtp("student@example.com", "654321");

        assertTrue(result);
        verify(redisTemplate).delete("otp:register:student@example.com");
    }

    @Test
    void verifyOtp_WhenMismatch_ShouldReturnFalse() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("otp:register:student@example.com")).thenReturn("654321");

        boolean result = otpService.verifyOtp("student@example.com", "111111");

        assertFalse(result);
        verify(redisTemplate, never()).delete(anyString());
    }
}

