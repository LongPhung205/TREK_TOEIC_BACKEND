package com.phungvanlong.trektoeic.teacher.service.impl;

import lombok.*;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherClassSummaryResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherDashboardOverviewResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherKpiStatsResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherProfileSummaryResponse;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.TeacherProfileRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.mapper.ScheduleMapper;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.teacher.mapper.TeacherMapper;
import com.phungvanlong.trektoeic.teacher.service.TeacherDashboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeacherDashboardServiceImpl implements TeacherDashboardService {

    private final AccountRepository accountRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final CourseClassRepository courseClassRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final TeacherMapper teacherMapper;
    private final ScheduleMapper scheduleMapper;

    @Override
    public TeacherDashboardOverviewResponse getTeacherOverview(Long teacherAccountId) {
        Account account = accountRepository.findById(teacherAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy tài khoản giảng viên"));

        // 1. Teacher Profile Summary
        TeacherProfileSummaryResponse profileSummary = buildProfileSummary(account);

        // 2. Assigned Classes
        List<CourseClass> classes = courseClassRepository.findByTeacherIdAndIsDeletedFalseOrderByStartDateAsc(teacherAccountId);
        List<TeacherClassSummaryResponse> assignedClassResponses = classes.stream()
                .map(this::mapClassToTeacherSummary)
                .collect(Collectors.toList());

        // 3. KPI Stats
        LocalDate today = LocalDate.now();
        LocalDate startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate endOfWeek = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        long activeClasses = classes.stream()
                .filter(c -> c.getStatus() == ClassStatus.OPEN || c.getStatus() == ClassStatus.FULL)
                .count();

        long totalStudents = classes.stream()
                .mapToLong(c -> c.getCurrentStudents() != null ? c.getCurrentStudents() : 0)
                .sum();

        long completedSessions = scheduledSessionRepository.countByTeacherIdAndStatusAndIsDeletedFalse(teacherAccountId, SessionStatus.COMPLETED);
        long totalSessions = scheduledSessionRepository.countByTeacherIdAndIsDeletedFalse(teacherAccountId);
        double completionRate = totalSessions > 0
                ? Math.round((completedSessions * 100.0 / totalSessions) * 10.0) / 10.0
                : 0.0;

        long weeklySessions = scheduledSessionRepository.countByTeacherIdAndSessionDateBetweenAndIsDeletedFalse(
                teacherAccountId, startOfWeek, endOfWeek);
        long todaySessionsCount = scheduledSessionRepository.countByTeacherIdAndSessionDateAndIsDeletedFalse(
                teacherAccountId, today);

        TeacherKpiStatsResponse kpiStats = TeacherKpiStatsResponse.builder()
                .activeClassesCount(activeClasses)
                .totalStudentsCount(totalStudents)
                .completedSessionsCount(completedSessions)
                .totalSessionsCount(totalSessions)
                .completionRatePercent(completionRate)
                .weeklySessionsCount(weeklySessions)
                .todaySessionsCount(todaySessionsCount)
                .build();

        // 4. Today's Sessions
        List<ScheduledSession> todayEntitySessions = scheduledSessionRepository.findTeacherSessionsBetween(teacherAccountId, today, today);
        List<ScheduledSessionResponse> todaySessionResponses = todayEntitySessions.stream()
                .map(this::mapSessionToResponse)
                .collect(Collectors.toList());

        // 5. Upcoming Sessions (next 14 days, max 10)
        LocalDate tomorrow = today.plusDays(1);
        LocalDate upcomingEnd = today.plusDays(14);
        List<ScheduledSession> upcomingEntitySessions = scheduledSessionRepository.findTeacherSessionsBetween(
                teacherAccountId, tomorrow, upcomingEnd);
        List<ScheduledSessionResponse> upcomingSessionResponses = upcomingEntitySessions.stream()
                .limit(10)
                .map(this::mapSessionToResponse)
                .collect(Collectors.toList());

        return TeacherDashboardOverviewResponse.builder()
                .profile(profileSummary)
                .kpi(kpiStats)
                .todaySessions(todaySessionResponses)
                .assignedClasses(assignedClassResponses)
                .upcomingSessions(upcomingSessionResponses)
                .build();
    }

    @Override
    public List<TeacherClassSummaryResponse> getTeacherClasses(Long teacherAccountId) {
        Account account = accountRepository.findById(teacherAccountId).orElse(null);
        List<CourseClass> classes;
        if (account != null && account.getRole() != null &&
                (account.getRole().getRoleCode() == RoleType.ADMIN || "ADMIN".equalsIgnoreCase(account.getRole().getRoleName()))) {
            classes = courseClassRepository.findByIsDeletedFalseOrderByStartDateAsc();
        } else {
            classes = courseClassRepository.findByTeacherIdAndIsDeletedFalseOrderByStartDateAsc(teacherAccountId);
        }
        return classes.stream()
                .map(this::mapClassToTeacherSummary)
                .collect(Collectors.toList());
    }

    @Override
    public List<ScheduledSessionResponse> getTeacherSchedule(Long teacherAccountId, LocalDate startDate, LocalDate endDate) {
        LocalDate start = (startDate != null) ? startDate : LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate end = (endDate != null) ? endDate : start.plusDays(27); // 4 weeks

        List<ScheduledSession> sessions = scheduledSessionRepository.findTeacherSessionsBetween(teacherAccountId, start, end);
        return sessions.stream()
                .map(this::mapSessionToResponse)
                .collect(Collectors.toList());
    }

    private TeacherProfileSummaryResponse buildProfileSummary(Account account) {
        Optional<TeacherProfile> tpOpt = teacherProfileRepository.findById(account.getId());
        return teacherMapper.toTeacherProfileSummary(account, tpOpt.orElse(null));
    }

    private TeacherClassSummaryResponse mapClassToTeacherSummary(CourseClass c) {
        long completedSessionsLong = scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(
                c.getId(), SessionStatus.COMPLETED);
        return teacherMapper.toTeacherClassSummary(c, (int) completedSessionsLong);
    }

    private ScheduledSessionResponse mapSessionToResponse(ScheduledSession session) {
        return scheduleMapper.toSessionResponse(session);
    }
}
