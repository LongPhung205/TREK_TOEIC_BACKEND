package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveQuizPollResultResponse {

    private Long quizId;
    private Long roomId;
    private long totalAnswers;
    private long countA;
    private long countB;
    private long countC;
    private long countD;
    private double percentA;
    private double percentB;
    private double percentC;
    private double percentD;
    private String correctOption;
    private String quizStatus;
}
