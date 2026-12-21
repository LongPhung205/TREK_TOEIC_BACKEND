package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.question.enums.PassageType;

import java.util.List;

/**
 * Question view served to students during an exam (TT03).
 * Intentionally excludes correctOption, explanation, and transcript to prevent inspection.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamQuestionItemResponse {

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
    private String questionType;
    private String topicTag;

    // Passage group details (for Part 3, 4, 6, 7)
    private Long passageId;
    private String passageCode;
    private String passageTitle;
    private String passageText;
    private String passageAudioUrl;
    private List<String> passageImageUrls;
    private PassageType passageType;
}
