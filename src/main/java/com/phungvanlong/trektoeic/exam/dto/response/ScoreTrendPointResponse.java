package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoreTrendPointResponse {
    private LocalDateTime submittedAt;
    private String testTitle;
    private Integer totalScore;
    private Integer totalCorrect;
    private Integer totalQuestions;
}
