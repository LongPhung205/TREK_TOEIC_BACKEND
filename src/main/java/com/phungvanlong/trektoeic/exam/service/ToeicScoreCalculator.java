package com.phungvanlong.trektoeic.exam.service;

import lombok.*;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.exam.entity.ToeicScoreTable;
import com.phungvanlong.trektoeic.exam.enums.ScoreSection;
import com.phungvanlong.trektoeic.exam.repository.ToeicScoreTableRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Standard ETS TOEIC score conversion calculator.
 * Caches conversion values in memory for O(1) performance with database and mathematical fallbacks.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ToeicScoreCalculator {

    private final ToeicScoreTableRepository scoreTableRepository;
    private final ConcurrentMap<String, Integer> scoreCache = new ConcurrentHashMap<>();

    @Data
    @Builder
    public static class ScoreResult {
        private int listeningScore;
        private int readingScore;
        private int totalScore;
    }

    @PostConstruct
    public void init() {
        refreshCache();
    }

    public synchronized void refreshCache() {
        try {
            List<ToeicScoreTable> entries = scoreTableRepository.findAll();
            for (ToeicScoreTable entry : entries) {
                scoreCache.put(getCacheKey(entry.getSection(), entry.getCorrectCount()), entry.getScaledScore());
            }
            log.info("Loaded {} TOEIC score conversion records into memory cache", entries.size());
        } catch (Exception e) {
            log.warn("Failed to preload score conversion records into cache: {}", e.getMessage());
        }
    }

    public ScoreResult calculate(int listeningCorrect, int readingCorrect) {
        int lCorrect = Math.max(0, Math.min(100, listeningCorrect));
        int rCorrect = Math.max(0, Math.min(100, readingCorrect));

        int lScore = getScaledScore(ScoreSection.LISTENING, lCorrect);
        int rScore = getScaledScore(ScoreSection.READING, rCorrect);

        return ScoreResult.builder()
                .listeningScore(lScore)
                .readingScore(rScore)
                .totalScore(lScore + rScore)
                .build();
    }

    private int getScaledScore(ScoreSection section, int count) {
        String key = getCacheKey(section, count);
        Integer score = scoreCache.get(key);
        if (score != null) {
            return score;
        }

        return scoreTableRepository.findBySectionAndCorrectCount(section, count)
                .map(ToeicScoreTable::getScaledScore)
                .orElseGet(() -> defaultFallback(section, count));
    }

    private String getCacheKey(ScoreSection section, int count) {
        return section.name() + ":" + count;
    }

    private int defaultFallback(ScoreSection section, int count) {
        if (count == 0) return 5;
        if (count >= 100) return 495;
        return (int) Math.round(5 + (count * 4.9));
    }
}
