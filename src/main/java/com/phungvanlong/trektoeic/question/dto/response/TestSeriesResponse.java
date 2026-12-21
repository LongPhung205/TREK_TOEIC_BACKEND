package com.phungvanlong.trektoeic.question.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TestSeriesResponse {
    private Long id;
    private String seriesCode;
    private String seriesName;
    private String category;
    private String imageUrl;
    private String description;
    private Integer targetYear;
    private int totalTests;
    private int publishedTests;
    private int totalQuestions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
