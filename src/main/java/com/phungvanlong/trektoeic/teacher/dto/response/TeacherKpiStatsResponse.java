package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherKpiStatsResponse {

    private long activeClassesCount;
    private long totalStudentsCount;
    private long completedSessionsCount;
    private long totalSessionsCount;
    private double completionRatePercent;
    private long weeklySessionsCount;
    private long todaySessionsCount;
}
