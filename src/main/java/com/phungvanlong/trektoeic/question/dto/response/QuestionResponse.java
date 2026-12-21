package com.phungvanlong.trektoeic.question.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionResponse {
    private Long id;
    private String questionCode;
    private Long passageId;
    private Short partNumber;
    private Short questionNumberInPart;
    private String questionText;
    private String audioUrl;
    private String imageUrl;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String correctOption;
    private DifficultyLevel difficulty;
    private String questionType;
    private String topicTag;
    private String targetScoreRange;
    private String explanation;
    private String transcript;
    private Long createdById;
    private String createdByName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
