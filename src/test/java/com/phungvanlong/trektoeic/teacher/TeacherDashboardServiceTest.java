package com.phungvanlong.trektoeic.teacher;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherClassSummaryResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherDashboardOverviewResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.TeacherProfileRepository;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import com.phungvanlong.trektoeic.schedule.mapper.ScheduleMapper;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.teacher.mapper.TeacherMapper;
import com.phungvanlong.trektoeic.teacher.service.impl.TeacherDashboardServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherDashboardServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TeacherProfileRepository teacherProfileRepository;

    @Mock
    private CourseClassRepository courseClassRepository;

    @Mock
    private ScheduledSessionRepository scheduledSessionRepository;

    @Spy
    private TeacherMapper teacherMapper = org.mapstruct.factory.Mappers.getMapper(TeacherMapper.class);

    @Spy
    private ScheduleMapper scheduleMapper = org.mapstruct.factory.Mappers.getMapper(ScheduleMapper.class);

    @InjectMocks
    private TeacherDashboardServiceImpl teacherDashboardService;

    private Account teacherAccount;
    private TeacherProfile teacherProfile;
    private CourseClass courseClass;
    private ScheduledSession scheduledSession;

    @BeforeEach
    void setUp() {
        UserProfile userProfile = UserProfile.builder()
                .fullName("Cô Mai Phương")
                .avatarUrl("https://example.com/avatar.jpg")
                .build();

        teacherAccount = Account.builder()
                .id(101L)
                .email("teacher.phuong@trektoeic.com")
                .phoneNumber("0988776655")
                .userProfile(userProfile)
                .build();

        teacherProfile = TeacherProfile.builder()
                .accountId(101L)
                .teacherCode("GV_PHUONG_990")
                .specialization("TOEIC 990+, Trưởng ban Chuyên môn")
                .toeicScore(990)
                .experienceYears(8)
                .certificateDetails("ETS Official 990/990, TESOL")
                .build();

        Course course = Course.builder()
                .id(1L)
                .courseName("TOEIC Nền Tảng 450+")
                .targetScore(450)
                .totalSessions(24)
                .build();

        courseClass = CourseClass.builder()
                .id(10L)
                .classCode("TOEIC450_K25_ONLINE")
                .className("Lớp TOEIC 450+ K25 Online Live")
                .course(course)
                .teacherId(101L)
                .teacher(teacherAccount)
                .learningFormat(LearningFormat.ONLINE)
                .maxStudents(25)
                .currentStudents(20)
                .startDate(LocalDate.now().minusDays(5))
                .endDate(LocalDate.now().plusDays(40))
                .status(ClassStatus.OPEN)
                .scheduleText("Thứ 2, 4, 6 (18:00 - 19:30)")
                .roomOrLink("LiveKit Room 101")
                .build();

        Classroom classroom = Classroom.builder()
                .id(1L)
                .code("P.201")
                .campus("CAU_GIAY")
                .build();

        scheduledSession = ScheduledSession.builder()
                .id(100L)
                .courseClass(courseClass)
                .sessionNumber(1)
                .sessionDate(LocalDate.now())
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(19, 30))
                .classroom(classroom)
                .teacher(teacherAccount)
                .isSubstitute(false)
                .sessionType(SessionType.REGULAR)
                .status(SessionStatus.SCHEDULED)
                .livekitRoomName("room-toeic450")
                .build();
    }

    @Test
    @DisplayName("Should return full teacher dashboard overview successfully")
    void testGetTeacherOverview_Success() {
        when(accountRepository.findById(101L)).thenReturn(Optional.of(teacherAccount));
        when(teacherProfileRepository.findById(101L)).thenReturn(Optional.of(teacherProfile));
        when(courseClassRepository.findByTeacherIdAndIsDeletedFalseOrderByStartDateAsc(101L))
                .thenReturn(List.of(courseClass));

        when(scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(eq(10L), eq(SessionStatus.COMPLETED)))
                .thenReturn(6L);
        when(scheduledSessionRepository.countByTeacherIdAndStatusAndIsDeletedFalse(eq(101L), eq(SessionStatus.COMPLETED)))
                .thenReturn(6L);
        when(scheduledSessionRepository.countByTeacherIdAndIsDeletedFalse(101L)).thenReturn(24L);
        when(scheduledSessionRepository.countByTeacherIdAndSessionDateBetweenAndIsDeletedFalse(eq(101L), any(), any()))
                .thenReturn(3L);
        when(scheduledSessionRepository.countByTeacherIdAndSessionDateAndIsDeletedFalse(eq(101L), any()))
                .thenReturn(1L);

        when(scheduledSessionRepository.findTeacherSessionsBetween(eq(101L), eq(LocalDate.now()), eq(LocalDate.now())))
                .thenReturn(List.of(scheduledSession));
        when(scheduledSessionRepository.findTeacherSessionsBetween(eq(101L), eq(LocalDate.now().plusDays(1)), any()))
                .thenReturn(Collections.emptyList());

        TeacherDashboardOverviewResponse overview = teacherDashboardService.getTeacherOverview(101L);

        assertThat(overview).isNotNull();
        assertThat(overview.getProfile()).isNotNull();
        assertThat(overview.getProfile().getFullName()).isEqualTo("Cô Mai Phương");
        assertThat(overview.getProfile().getTeacherCode()).isEqualTo("GV_PHUONG_990");
        assertThat(overview.getProfile().getToeicScore()).isEqualTo(990);

        assertThat(overview.getKpi()).isNotNull();
        assertThat(overview.getKpi().getActiveClassesCount()).isEqualTo(1L);
        assertThat(overview.getKpi().getTotalStudentsCount()).isEqualTo(20L);
        assertThat(overview.getKpi().getCompletedSessionsCount()).isEqualTo(6L);
        assertThat(overview.getKpi().getCompletionRatePercent()).isEqualTo(25.0);
        assertThat(overview.getKpi().getTodaySessionsCount()).isEqualTo(1L);
        assertThat(overview.getKpi().getWeeklySessionsCount()).isEqualTo(3L);

        assertThat(overview.getTodaySessions()).hasSize(1);
        assertThat(overview.getTodaySessions().get(0).getClassCode()).isEqualTo("TOEIC450_K25_ONLINE");

        assertThat(overview.getAssignedClasses()).hasSize(1);
        TeacherClassSummaryResponse classSummary = overview.getAssignedClasses().get(0);
        assertThat(classSummary.getCurrentStudents()).isEqualTo(20);
        assertThat(classSummary.getCapacityRatePercent()).isEqualTo(80.0);
        assertThat(classSummary.getProgressPercent()).isEqualTo(25.0);
    }

    @Test
    @DisplayName("Should throw AppException when teacher account is not found")
    void testGetTeacherOverview_NotFound() {
        when(accountRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teacherDashboardService.getTeacherOverview(999L))
                .isInstanceOf(AppException.class);
    }

    @Test
    @DisplayName("Should return teacher classes list correctly")
    void testGetTeacherClasses() {
        when(courseClassRepository.findByTeacherIdAndIsDeletedFalseOrderByStartDateAsc(101L))
                .thenReturn(List.of(courseClass));
        when(scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(eq(10L), eq(SessionStatus.COMPLETED)))
                .thenReturn(12L);

        List<TeacherClassSummaryResponse> classes = teacherDashboardService.getTeacherClasses(101L);

        assertThat(classes).hasSize(1);
        assertThat(classes.get(0).getClassCode()).isEqualTo("TOEIC450_K25_ONLINE");
        assertThat(classes.get(0).getProgressPercent()).isEqualTo(50.0);
    }

    @Test
    @DisplayName("Should return all classes when user is ADMIN")
    void testGetTeacherClasses_AdminRole() {
        Role adminRole = Role.builder()
                .id(4)
                .roleCode(RoleType.ADMIN)
                .roleName("ADMIN")
                .build();
        Account adminAccount = Account.builder()
                .id(1L)
                .email("admin@trektoeic.com")
                .role(adminRole)
                .build();

        when(accountRepository.findById(1L)).thenReturn(Optional.of(adminAccount));
        when(courseClassRepository.findByIsDeletedFalseOrderByStartDateAsc())
                .thenReturn(List.of(courseClass));
        when(scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(eq(10L), eq(SessionStatus.COMPLETED)))
                .thenReturn(12L);

        List<TeacherClassSummaryResponse> classes = teacherDashboardService.getTeacherClasses(1L);

        assertThat(classes).hasSize(1);
        assertThat(classes.get(0).getClassCode()).isEqualTo("TOEIC450_K25_ONLINE");
    }

    @Test
    @DisplayName("Should return teacher schedule within date range")
    void testGetTeacherSchedule() {
        LocalDate start = LocalDate.now();
        LocalDate end = LocalDate.now().plusDays(7);

        when(scheduledSessionRepository.findTeacherSessionsBetween(101L, start, end))
                .thenReturn(List.of(scheduledSession));

        List<ScheduledSessionResponse> sessions = teacherDashboardService.getTeacherSchedule(101L, start, end);

        assertThat(sessions).hasSize(1);
        assertThat(sessions.get(0).getId()).isEqualTo(100L);
        assertThat(sessions.get(0).getTeacherName()).isEqualTo("Cô Mai Phương");
    }
}
