package com.phungvanlong.trektoeic.question.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TestQuestionItemResponse {
    private Long id;
    private Short displayOrder;
    private String section;
    private QuestionResponse question;
    private QuestionPassageResponse passage;
}
