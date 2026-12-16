package com.phungvanlong.trektoeic.auth.service;

/**
 * Service for token blacklisting (on logout) and refresh token caching via Redis.
 * Follows the high-performance architecture from jwt-spring-angular skill.
 */
public interface TokenBlacklistService {

    /**
     * Blacklist an access token until its remaining TTL expires.
     *
     * @param accessToken Raw JWT access token
     * @param remainingTtlMs Milliseconds remaining before token naturally expires
     */
    void blacklistAccessToken(String accessToken, long remainingTtlMs);

    /**
     * Check if an access token is in the Redis blacklist (O(1)).
     *
     * @param accessToken Raw JWT access token
     * @return true if token is revoked/blacklisted, false otherwise
     */
    boolean isAccessTokenBlacklisted(String accessToken);

    /**
     * Store active refresh token in Redis with email as owner.
     *
     * @param email User email
     * @param refreshToken Raw JWT refresh token
     * @param ttlMs Time to live in milliseconds
     */
    void saveRefreshToken(String email, String refreshToken, long ttlMs);

    /**
     * Get owner email associated with a refresh token from Redis.
     *
     * @param refreshToken Raw JWT refresh token
     * @return Owner email or null if not found/expired
     */
    String getRefreshTokenEmail(String refreshToken);

    /**
     * Remove refresh token from Redis (used on logout or token rotation).
     *
     * @param refreshToken Raw JWT refresh token
     */
    void deleteRefreshToken(String refreshToken);

    long getAccountAccessTokenVersion(Long accountId);

    long incrementAccountAccessTokenVersion(Long accountId);

    boolean isAccountAccessTokenVersionCurrent(Long accountId, long tokenVersion);
}

