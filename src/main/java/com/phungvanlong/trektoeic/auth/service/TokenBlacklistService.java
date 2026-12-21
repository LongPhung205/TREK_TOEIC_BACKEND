package com.phungvanlong.trektoeic.auth.service;

/**
 * Service for token blacklisting (on logout) and refresh token caching via Redis.
 * Follows the high-performance architecture from jwt-spring-angular skill.
 */
public interface TokenBlacklistService {

    /**
     * Blacklist an access token until its remaining TTL expires.
     *
     * @param accessTokenJti Unique ID from the signed access token
     * @param remainingTtlMs Milliseconds remaining before token naturally expires
     */
    void blacklistAccessToken(String accessTokenJti, long remainingTtlMs);

    /**
     * Check if an access token is in the Redis blacklist (O(1)).
     *
     * @param accessTokenJti Unique ID from the signed access token
     * @return true if token is revoked/blacklisted, false otherwise
     */
    boolean isAccessTokenBlacklisted(String accessTokenJti);

    /**
     * Store active refresh token in Redis with email as owner.
     *
     * @param email User email
     * @param refreshTokenJti Unique ID from the signed refresh token
     * @param ttlMs Time to live in milliseconds
     */
    void saveRefreshToken(String email, String refreshTokenJti, long ttlMs);

    /**
     * Get owner email associated with a refresh token from Redis.
     *
     * @param refreshTokenJti Unique ID from the signed refresh token
     * @return Owner email or null if not found/expired
     */
    String getRefreshTokenEmail(String refreshTokenJti);

    /**
     * Remove refresh token from Redis (used on logout or token rotation).
     *
     * @param refreshTokenJti Unique ID from the signed refresh token
     */
    void deleteRefreshToken(String refreshTokenJti);

    long getAccountAccessTokenVersion(Long accountId);

    long incrementAccountAccessTokenVersion(Long accountId);

    boolean isAccountAccessTokenVersionCurrent(Long accountId, long tokenVersion);

    void revokeSessionAccess(Long sessionId, long ttlMs);

    boolean isSessionAccessRevoked(Long sessionId);
}

