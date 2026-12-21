package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScoreHistoryItemDto {

    private String testName;
    private LocalDate testDate;
    private Integer listeningScore;
    private Integer readingScore;
    private Integer totalScore;
    private Integer targetScore;
}

