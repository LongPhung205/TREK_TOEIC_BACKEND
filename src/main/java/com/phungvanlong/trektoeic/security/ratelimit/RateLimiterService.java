package com.phungvanlong.trektoeic.security.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window rate limiter service.
 * Tracks client requests per action to prevent brute-force or spam attacks.
 */
@Service
public class RateLimiterService {

    private final Map<String, Deque<Long>> requestLogs = new ConcurrentHashMap<>();

    /**
     * Attempts to acquire an execution permit.
     *
     * @param clientKey IP or unique client identifier
     * @param action Target operation (e.g. "apply-voucher")
     * @param maxRequests Maximum allowed requests within the time window
     * @param windowSeconds Duration of the rate window in seconds
     * @return true if permitted, false if rate limit exceeded
     */
    public synchronized boolean tryAcquire(String clientKey, String action, int maxRequests, long windowSeconds) {
        String key = action + ":" + clientKey;
        long now = System.currentTimeMillis();
        long windowStart = now - (windowSeconds * 1000L);

        Deque<Long> timestamps = requestLogs.computeIfAbsent(key, k -> new ArrayDeque<>());

        // Evict expired timestamps
        while (!timestamps.isEmpty() && timestamps.peekFirst() < windowStart) {
            timestamps.pollFirst();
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
        requestLogs.clear();
    }
}

