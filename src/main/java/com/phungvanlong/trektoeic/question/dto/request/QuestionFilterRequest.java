package com.phungvanlong.trektoeic.question.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionFilterRequest {

    private Short partNumber;
    private DifficultyLevel difficulty;
    private String questionType;
    private String topicTag;
    private String keyword;
    private Long passageId;
    private String series;
}
