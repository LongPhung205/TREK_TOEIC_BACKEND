package com.phungvanlong.trektoeic.exam.service;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.exam.dto.request.StudentAnswerDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

/**
 * Handles Redis caching for in-progress student answers during exams (Auto-save).
 * Includes resilient error handling so Redis downtime will not disrupt the exam taking experience.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExamRedisService {

    private static final String ATTEMPT_KEY_PREFIX = "attempt:";
    private static final long ATTEMPT_TTL_HOURS = 3;

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    public void saveProgress(Long attemptId, List<StudentAnswerDto> answers) {
        if (attemptId == null) {
            return;
        }
        try {
            String key = ATTEMPT_KEY_PREFIX + attemptId;
            redisTemplate.opsForValue().set(key, answers, Duration.ofHours(ATTEMPT_TTL_HOURS));
        } catch (Exception e) {
            log.warn("Redis saveProgress unavailable for attempt {}: {}", attemptId, e.getMessage());
        }
    }

    public List<StudentAnswerDto> getProgress(Long attemptId) {
        if (attemptId == null) {
            return Collections.emptyList();
        }
        try {
            String key = ATTEMPT_KEY_PREFIX + attemptId;
            Object raw = redisTemplate.opsForValue().get(key);
            if (raw == null) {
                return Collections.emptyList();
            }
            return objectMapper.convertValue(raw, new TypeReference<List<StudentAnswerDto>>() {});
        } catch (Exception e) {
            log.warn("Redis getProgress unavailable for attempt {}: {}", attemptId, e.getMessage());
            return Collections.emptyList();
        }
    }

    public void deleteProgress(Long attemptId) {
        if (attemptId == null) {
            return;
        }
        try {
            String key = ATTEMPT_KEY_PREFIX + attemptId;
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Redis deleteProgress unavailable for attempt {}: {}", attemptId, e.getMessage());
        }
    }
}
