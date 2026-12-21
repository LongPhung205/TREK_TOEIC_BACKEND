package com.phungvanlong.trektoeic.live.service;

import lombok.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveWhiteboardService {

    private final RedisTemplate<String, Object> redisTemplate;

    public void saveStroke(Long roomId, String strokeJson) {
        String key = "livekit:whiteboard:" + roomId + ":strokes";
        redisTemplate.opsForList().rightPush(key, strokeJson);
        redisTemplate.expire(key, Duration.ofHours(6));
    }

    public List<String> getStrokes(Long roomId) {
        String key = "livekit:whiteboard:" + roomId + ":strokes";
        List<Object> raw = redisTemplate.opsForList().range(key, 0, -1);
        if (raw == null) return List.of();
        return raw.stream().map(Object::toString).toList();
    }

    public void clearWhiteboard(Long roomId) {
        String key = "livekit:whiteboard:" + roomId + ":strokes";
        redisTemplate.delete(key);
    }
}

