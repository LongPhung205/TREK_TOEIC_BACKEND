package com.phungvanlong.trektoeic.teacher.service.impl;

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
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherClassSummaryResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherDashboardOverviewResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherKpiStatsResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherProfileSummaryResponse;
import com.phungvanlong.trektoeic.teacher.service.TeacherDashboardService;
import lombok.RequiredArgsConstructor;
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
        UserProfile up = account.getUserProfile();
        Optional<TeacherProfile> tpOpt = teacherProfileRepository.findById(account.getId());

        TeacherProfile tp = tpOpt.orElse(null);

        return TeacherProfileSummaryResponse.builder()
                .accountId(account.getId())
                .email(account.getEmail())
                .fullName(up != null ? up.getFullName() : account.getEmail())
                .avatarUrl(up != null ? up.getAvatarUrl() : null)
                .phoneNumber(account.getPhoneNumber())
                .teacherCode(tp != null ? tp.getTeacherCode() : null)
                .specialization(tp != null ? tp.getSpecialization() : null)
                .toeicScore(tp != null ? tp.getToeicScore() : null)
                .experienceYears(tp != null ? tp.getExperienceYears() : null)
                .certificateDetails(tp != null ? tp.getCertificateDetails() : null)
                .build();
    }

    private TeacherClassSummaryResponse mapClassToTeacherSummary(CourseClass c) {
        int max = c.getMaxStudents() != null ? c.getMaxStudents() : 0;
        int current = c.getCurrentStudents() != null ? c.getCurrentStudents() : 0;
        double capacityRate = max > 0 ? Math.round((current * 100.0 / max) * 10.0) / 10.0 : 0.0;

        int totalSessions = (c.getCourse() != null && c.getCourse().getTotalSessions() != null)
                ? c.getCourse().getTotalSessions()
                : 24;

        long completedSessionsLong = scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(
                c.getId(), SessionStatus.COMPLETED);
        int completedSessions = (int) completedSessionsLong;
        double progress = totalSessions > 0 ? Math.round((completedSessions * 100.0 / totalSessions) * 10.0) / 10.0 : 0.0;

        String courseTitle = c.getCourse() != null ? c.getCourse().getCourseName() : null;
        Integer targetScore = c.getCourse() != null ? c.getCourse().getTargetScore() : null;

        String teacherName = null;
        if (c.getTeacher() != null) {
            teacherName = c.getTeacher().getUserProfile() != null
                    ? c.getTeacher().getUserProfile().getFullName()
                    : c.getTeacher().getEmail();
        } else if (c.getTeacherId() != null) {
            Account teacherAcc = accountRepository.findById(c.getTeacherId()).orElse(null);
            if (teacherAcc != null) {
                teacherName = teacherAcc.getUserProfile() != null
                        ? teacherAcc.getUserProfile().getFullName()
                        : teacherAcc.getEmail();
            }
        }

        return TeacherClassSummaryResponse.builder()
                .classId(c.getId())
                .classCode(c.getClassCode())
                .className(c.getClassName())
                .courseTitle(courseTitle)
                .targetScore(targetScore)
                .learningFormat(c.getLearningFormat())
                .classroomName(c.getRoomOrLink())
                .roomOrLink(c.getRoomOrLink())
                .bannerUrl(c.getBannerUrl() != null && !c.getBannerUrl().isBlank() ? c.getBannerUrl() : (c.getCourse() != null ? c.getCourse().getBannerUrl() : null))
                .teacherId(c.getTeacherId())
                .teacherName(teacherName)
                .currentStudents(current)
                .maxStudents(max)
                .capacityRatePercent(capacityRate)
                .completedSessions(completedSessions)
                .totalSessions(totalSessions)
                .progressPercent(progress)
                .startDate(c.getStartDate())
                .endDate(c.getEndDate())
                .status(c.getStatus())
                .scheduleText(c.getScheduleText())
                .build();
    }

    private ScheduledSessionResponse mapSessionToResponse(ScheduledSession session) {
        String teacherName = null;
        if (session.getTeacher() != null) {
            teacherName = session.getTeacher().getUserProfile() != null
                    ? session.getTeacher().getUserProfile().getFullName()
                    : session.getTeacher().getEmail();
        }

        String originalTeacherName = null;
        if (session.getOriginalTeacher() != null) {
            originalTeacherName = session.getOriginalTeacher().getUserProfile() != null
                    ? session.getOriginalTeacher().getUserProfile().getFullName()
                    : session.getOriginalTeacher().getEmail();
        }

        return ScheduledSessionResponse.builder()
                .id(session.getId())
                .classId(session.getCourseClass() != null ? session.getCourseClass().getId() : null)
                .classCode(session.getCourseClass() != null ? session.getCourseClass().getClassCode() : null)
                .className(session.getCourseClass() != null ? session.getCourseClass().getClassName() : null)
                .courseName(session.getCourseClass() != null && session.getCourseClass().getCourse() != null
                        ? session.getCourseClass().getCourse().getCourseName() : null)
                .learningFormat(session.getCourseClass() != null ? session.getCourseClass().getLearningFormat() : null)
                .sessionNumber(session.getSessionNumber())
                .sessionDate(session.getSessionDate())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .classroomId(session.getClassroom() != null ? session.getClassroom().getId() : null)
                .classroomCode(session.getClassroom() != null ? session.getClassroom().getCode() : null)
                .classroomCampus(session.getClassroom() != null ? session.getClassroom().getCampus() : null)
                .teacherId(session.getTeacher() != null ? session.getTeacher().getId() : null)
                .teacherName(teacherName)
                .isSubstitute(session.getIsSubstitute())
                .originalTeacherId(session.getOriginalTeacher() != null ? session.getOriginalTeacher().getId() : null)
                .originalTeacherName(originalTeacherName)
                .sessionType(session.getSessionType())
                .status(session.getStatus())
                .livekitRoomName(session.getLivekitRoomName())
                .note(session.getNote())
                .build();
    }
}
