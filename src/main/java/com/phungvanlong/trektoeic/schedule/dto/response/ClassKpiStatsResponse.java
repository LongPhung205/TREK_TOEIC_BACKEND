package com.phungvanlong.trektoeic.schedule.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassKpiStatsResponse {

    private long totalClasses;
    private long openClasses;
    private long inProgressClasses;
    private long totalStudents;
}
