package com.phungvanlong.trektoeic.question.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.PassageType;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionPassageDetailResponse {
    private Long id;
    private String passageCode;
    private Short partNumber;
    private String passageTitle;
    private String passageText;
    private String audioUrl;
    private List<String> imageUrls;
    private PassageType passageType;
    private Long createdById;
    private String createdByName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int questionCount;
    private List<QuestionResponse> questions;
}
