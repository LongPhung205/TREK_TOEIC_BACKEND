package com.phungvanlong.trektoeic.teacher.service;

import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherClassSummaryResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherDashboardOverviewResponse;

import java.time.LocalDate;
import java.util.List;

public interface TeacherDashboardService {

    TeacherDashboardOverviewResponse getTeacherOverview(Long teacherAccountId);

    List<TeacherClassSummaryResponse> getTeacherClasses(Long teacherAccountId);

    List<ScheduledSessionResponse> getTeacherSchedule(Long teacherAccountId, LocalDate startDate, LocalDate endDate);
}
