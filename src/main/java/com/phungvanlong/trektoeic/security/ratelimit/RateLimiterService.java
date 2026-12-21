package com.phungvanlong.trektoeic.security.ratelimit;

import lombok.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Distributed rate limiter service backed by Redis with in-memory fallback.
 * Tracks client requests per action to prevent brute-force or spam attacks.
 */
@Slf4j
@Service
public class RateLimiterService {

    private final StringRedisTemplate stringRedisTemplate;
    private final Map<String, Deque<Long>> inMemoryLogs = new ConcurrentHashMap<>();

    public RateLimiterService() {
        this.stringRedisTemplate = null;
    }

    @Autowired(required = false)
    public RateLimiterService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * Attempts to acquire an execution permit.
     *
     * @param clientKey IP or unique client identifier
     * @param action Target operation (e.g. "apply-voucher")
     * @param maxRequests Maximum allowed requests within the time window
     * @param windowSeconds Duration of the rate window in seconds
     * @return true if permitted, false if rate limit exceeded
     */
    public boolean tryAcquire(String clientKey, String action, int maxRequests, long windowSeconds) {
        if (stringRedisTemplate != null) {
            return tryAcquireRedis(clientKey, action, maxRequests, windowSeconds);
        }
        return tryAcquireInMemory(clientKey, action, maxRequests, windowSeconds);
    }

    private boolean tryAcquireRedis(String clientKey, String action, int maxRequests, long windowSeconds) {
        String key = "ratelimit:" + action + ":" + clientKey;
        try {
            Long count = stringRedisTemplate.opsForValue().increment(key);
            if (count != null && count == 1) {
                stringRedisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
            }
            return count != null && count <= maxRequests;
        } catch (Exception ex) {
            log.warn("Redis rate limiter unavailable, falling back to in-memory: {}", ex.getMessage());
            return tryAcquireInMemory(clientKey, action, maxRequests, windowSeconds);
        }
    }

    private synchronized boolean tryAcquireInMemory(String clientKey, String action, int maxRequests, long windowSeconds) {
        String key = action + ":" + clientKey;
        long now = System.currentTimeMillis();
        long windowStart = now - (windowSeconds * 1000L);

        Deque<Long> timestamps = inMemoryLogs.computeIfAbsent(key, k -> new ArrayDeque<>());

        // Evict expired timestamps
        while (!timestamps.isEmpty() && timestamps.peekFirst() < windowStart) {
            timestamps.pollFirst();
        }

        // Clean up empty keys to prevent memory leak
        if (timestamps.isEmpty()) {
            inMemoryLogs.remove(key);
            timestamps = inMemoryLogs.computeIfAbsent(key, k -> new ArrayDeque<>());
        }

        if (timestamps.size() >= maxRequests) {
            return false;
        }

        timestamps.addLast(now);
        return true;
    }

    /**
     * Resolves real client IP address from HttpServletRequest (supporting X-Forwarded-For).
     */
    public String resolveClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null || xfHeader.isEmpty() || "unknown".equalsIgnoreCase(xfHeader)) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0].trim();
    }

    /**
     * Clears internal state (for testing purposes).
     */
    public void reset() {
        inMemoryLogs.clear();
        if (stringRedisTemplate != null) {
            try {
                var keys = stringRedisTemplate.keys("ratelimit:*");
                if (keys != null && !keys.isEmpty()) {
                    stringRedisTemplate.delete(keys);
                }
            } catch (Exception ignored) {
            }
        }
    }
}
