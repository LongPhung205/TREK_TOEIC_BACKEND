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
public class LiveQuizResponse {

    private Long id;
    private Long roomId;
    private Short partNumber;
    private String questionText;
    private String audioUrl;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String correctOption;
    private String quizStatus;
    private LocalDateTime createdAt;
    private long totalAnswers;
}
