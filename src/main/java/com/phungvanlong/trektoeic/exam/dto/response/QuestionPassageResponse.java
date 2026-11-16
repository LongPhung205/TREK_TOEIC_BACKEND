package com.phungvanlong.trektoeic.exam.dto.response;

import com.phungvanlong.trektoeic.exam.enums.PassageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionPassageResponse {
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
}
