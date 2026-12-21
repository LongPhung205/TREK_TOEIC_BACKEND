package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Breakdown metric item representing students enrolled per target TOEIC score band.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminTargetScoreStatResponse {

    private Integer targetScore;
    private String label;
    private long studentCount;
    private double percentage;
}

