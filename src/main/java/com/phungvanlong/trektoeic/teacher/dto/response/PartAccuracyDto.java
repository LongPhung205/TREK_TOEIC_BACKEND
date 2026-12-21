package com.phungvanlong.trektoeic.teacher.dto.response;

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
public class PartAccuracyDto {

    private Short partNumber;
    private String partName;       // PART_1, PART_2, ... PART_7
    private String partLabel;      // Mô tả tranh, Hỏi - đáp, Đoạn hội thoại...
    private Integer totalQuestions;
    private Integer correctQuestions;
    private Double accuracyPercent; // 0.0 - 100.0%
}

