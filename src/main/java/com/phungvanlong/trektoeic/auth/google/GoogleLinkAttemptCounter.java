package com.phungvanlong.trektoeic.auth.google;

import lombok.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
public class GoogleLinkAttemptCounter {
    private static final String KEY_PREFIX = "auth:google:link:attempts:";
    private static final DefaultRedisScript<Long> CONSUME_ATTEMPT = new DefaultRedisScript<>(
            "local attempts = redis.call('INCR', KEYS[1]); " +
                    "if attempts == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]); end; " +
                    "return attempts;",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    public long consume(String challengeId, Duration ttl) {
        long ttlSeconds = Math.max(1, ttl.getSeconds());
        Long attempts = redisTemplate.execute(CONSUME_ATTEMPT,
                List.of(KEY_PREFIX + challengeId), Long.toString(ttlSeconds));
        if (attempts == null) throw new IllegalStateException("Unable to consume Google account link OTP attempt");
        return attempts;
    }

    public void clear(String challengeId) {
        redisTemplate.delete(KEY_PREFIX + challengeId);
    }
}
