package com.phungvanlong.trektoeic.question.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateGroupedQuestionRequest {

    private String questionCode;

    private Short questionNumberInPart;

    private String questionText;

    private String audioUrl;

    private String imageUrl;

    private String optionA;

    private String optionB;

    private String optionC;

    private String optionD;

    @NotBlank
    private String correctOption;

    @NotNull
    private DifficultyLevel difficulty;

    private String questionType;

    private String topicTag;

    private String targetScoreRange;

    @NotBlank
    private String explanation;

    private String transcript;
}
