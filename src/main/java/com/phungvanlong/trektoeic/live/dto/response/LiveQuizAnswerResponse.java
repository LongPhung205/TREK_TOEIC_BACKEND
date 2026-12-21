package com.phungvanlong.trektoeic.live.dto.response;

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
public class LiveQuizAnswerResponse {

    private Long id;
    private Long quizId;
    private Long studentId;
    private String chosenOption;
    private Boolean isCorrect;
    private LocalDateTime answeredAt;
}
