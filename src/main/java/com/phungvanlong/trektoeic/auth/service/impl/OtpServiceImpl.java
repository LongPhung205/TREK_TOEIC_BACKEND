package com.phungvanlong.trektoeic.auth.service.impl;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.auth.service.OtpService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private static final String OTP_PREFIX = "otp:register:";
    private static final String COOLDOWN_PREFIX = "otp_cooldown:";
    private static final String REGISTER_DATA_PREFIX = "register_data:";

    private static final long OTP_TTL_SECONDS = 300L; // 5 minutes
    private static final long COOLDOWN_TTL_SECONDS = 60L; // 60 seconds

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String generateOtp(String email) {
        int code = 100000 + secureRandom.nextInt(900000);
        String otp = String.valueOf(code);

        String otpKey = OTP_PREFIX + email;
        String cooldownKey = COOLDOWN_PREFIX + email;

        redisTemplate.opsForValue().set(otpKey, otp, Duration.ofSeconds(OTP_TTL_SECONDS));
        redisTemplate.opsForValue().set(cooldownKey, "ACTIVE", Duration.ofSeconds(COOLDOWN_TTL_SECONDS));

        log.info("Generated OTP for email {} with TTL {}s", email, OTP_TTL_SECONDS);
        return otp;
    }

    @Override
    public boolean canResendOtp(String email) {
        String cooldownKey = COOLDOWN_PREFIX + email;
        return !Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey));
    }

    @Override
    public boolean verifyOtp(String email, String otp) {
        String otpKey = OTP_PREFIX + email;
        Object storedOtp = redisTemplate.opsForValue().get(otpKey);

        if (storedOtp == null) {
            log.warn("OTP for email {} not found or expired", email);
            return false;
        }

        if (storedOtp.toString().equals(otp)) {
            redisTemplate.delete(otpKey);
            log.info("OTP verified successfully for email {}", email);
            return true;
        }

        log.warn("Invalid OTP entered for email {}", email);
        return false;
    }

    @Override
    public void saveRegistrationData(String email, Object data, long ttlSeconds) {
        String dataKey = REGISTER_DATA_PREFIX + email;
        try {
            String json = objectMapper.writeValueAsString(data);
            redisTemplate.opsForValue().set(dataKey, json, Duration.ofSeconds(ttlSeconds));
            log.info("Saved temporary registration data for email {}", email);
        } catch (Exception ex) {
            log.error("Failed to serialize registration data for email {}: {}", email, ex.getMessage());
            throw new RuntimeException("Lỗi lưu trữ dữ liệu đăng ký tạm thời", ex);
        }
    }

    @Override
    public <T> T getRegistrationData(String email, Class<T> clazz) {
        String dataKey = REGISTER_DATA_PREFIX + email;
        try {
            Object raw = redisTemplate.opsForValue().get(dataKey);
            if (raw == null) {
                return null;
            }
            return objectMapper.readValue(raw.toString(), clazz);
        } catch (Exception ex) {
            log.error("Failed to deserialize registration data for email {}: {}", email, ex.getMessage());
            return null;
        }
    }

    @Override
    public void deleteRegistrationData(String email) {
        String dataKey = REGISTER_DATA_PREFIX + email;
        redisTemplate.delete(dataKey);
        log.info("Deleted temporary registration data for email {}", email);
    }
}

