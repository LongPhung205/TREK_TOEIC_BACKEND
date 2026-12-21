package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentResultsSummaryResponse {
    private long totalAttempts;
    private Integer highestScore;
    private Integer latestScore;
    private Integer listeningScore;
    private Integer readingScore;
    private Integer improvement;
    private List<ScoreTrendPointResponse> scoreTrend;
}
