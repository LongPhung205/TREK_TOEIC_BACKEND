package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.question.enums.PassageType;

import java.util.List;

/**
 * Detailed question breakdown for TT05 (Review & Explanations).
 * Fully discloses correctOption, explanation, and transcript.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionReviewItemResponse {

    private Long questionId;
    private Integer displayOrder;
    private String section;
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
    private String selectedOption;
    private Boolean isCorrect;
    private Boolean isFlagged;
    private String explanation;
    private String transcript;
    private String questionType;
    private String topicTag;

    // Passage details
    private Long passageId;
    private String passageCode;
    private String passageTitle;
    private String passageText;
    private String passageAudioUrl;
    private List<String> passageImageUrls;
    private PassageType passageType;
}
