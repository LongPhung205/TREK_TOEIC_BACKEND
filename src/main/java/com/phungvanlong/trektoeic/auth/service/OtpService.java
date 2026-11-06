package com.phungvanlong.trektoeic.auth.service;

/**
 * Service for OTP generation, verification, and temporary registration state in Redis.
 */
public interface OtpService {

    /**
     * Generate 6-digit OTP, store in Redis with TTL 300s, and activate 60s resend cooldown.
     *
     * @param email User email
     * @return 6-digit OTP string
     */
    String generateOtp(String email);

    /**
     * Check if user is eligible to request a new OTP (cooldown check >= 60s).
     *
     * @param email User email
     * @return true if allowed to resend, false if still in cooldown
     */
    boolean canResendOtp(String email);

    /**
     * Verify OTP input against stored OTP in Redis.
     *
     * @param email User email
     * @param otp 6-digit OTP code submitted by user
     * @return true if OTP is valid and matches, false otherwise
     */
    boolean verifyOtp(String email, String otp);

    /**
     * Save temporary registration data to Redis while waiting for OTP verification.
     *
     * @param email User email
     * @param data Temporary registration payload
     * @param ttlSeconds TTL in seconds
     */
    void saveRegistrationData(String email, Object data, long ttlSeconds);

    /**
     * Retrieve temporary registration data from Redis.
     *
     * @param email User email
     * @param clazz Target class type
     * @return Deserialized registration data or null
     */
    <T> T getRegistrationData(String email, Class<T> clazz);

    /**
     * Delete temporary registration data from Redis once account is activated.
     *
     * @param email User email
     */
    void deleteRegistrationData(String email);
}

