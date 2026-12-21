package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherDashboardOverviewResponse {

    private TeacherProfileSummaryResponse profile;
    private TeacherKpiStatsResponse kpi;
    private List<ScheduledSessionResponse> todaySessions;
    private List<TeacherClassSummaryResponse> assignedClasses;
    private List<ScheduledSessionResponse> upcomingSessions;
}
