package com.phungvanlong.trektoeic.schedule;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.dto.request.AssignSubstituteRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.CancelSessionRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.RescheduleSessionRequest;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.schedule.mapper.ScheduleMapper;
import com.phungvanlong.trektoeic.schedule.service.ScheduleConflictValidator;
import com.phungvanlong.trektoeic.schedule.service.SessionNotificationService;
import com.phungvanlong.trektoeic.schedule.service.impl.SessionCoordinationServiceImpl;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class SessionCoordinationServiceTest {

    @Mock
    private ScheduledSessionRepository scheduledSessionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ClassroomRepository classroomRepository;

    @Mock
    private ScheduleConflictValidator conflictValidator;

    @Mock
    private SessionNotificationService notificationService;

    @Spy
    private ScheduleMapper scheduleMapper = org.mapstruct.factory.Mappers.getMapper(ScheduleMapper.class);

    @InjectMocks
    private SessionCoordinationServiceImpl coordinationService;

    private Account teacherA;
    private Account teacherB;
    private Classroom classroom1;
    private CourseClass courseClass;
    private ScheduledSession session;

    @BeforeEach
    void setUp() {
        teacherA = Account.builder()
                .id(1L)
                .email("teacherA@trektoeic.com")
                .phoneNumber("0912345678")
                .userProfile(UserProfile.builder().fullName("Thầy Phùng Long").build())
                .build();

        teacherB = Account.builder()
                .id(2L)
                .email("teacherB@trektoeic.com")
                .phoneNumber("0987654321")
                .userProfile(UserProfile.builder().fullName("Cô Nguyễn Linh").build())
                .build();

        classroom1 = Classroom.builder()
                .id(10L)
                .code("CG-P201")
                .campus("CAU_GIAY")
                .capacity(30)
                .build();

        courseClass = CourseClass.builder()
                .id(100L)
                .classCode("TOEIC650-K01")
                .className("Lớp TOEIC 650 K01")
                .maxStudents(25)
                .build();

        session = ScheduledSession.builder()
                .id(501L)
                .courseClass(courseClass)
                .sessionNumber(5)
                .sessionDate(LocalDate.of(2026, 11, 20))
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(20, 0))
                .classroom(classroom1)
                .teacher(teacherA)
                .isSubstitute(false)
                .sessionType(SessionType.REGULAR)
                .status(SessionStatus.SCHEDULED)
                .build();
    }

    @Test
    @DisplayName("Should assign substitute teacher successfully and notify students")
    void testAssignSubstitute_Success() {
        when(scheduledSessionRepository.findById(501L)).thenReturn(Optional.of(session));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(teacherB));
        when(scheduledSessionRepository.save(any(ScheduledSession.class))).thenAnswer(i -> i.getArgument(0));

        AssignSubstituteRequest request = AssignSubstituteRequest.builder()
                .substituteTeacherId(2L)
                .reason("Thầy Long bận công tác đột xuất")
                .build();

        ScheduledSessionResponse response = coordinationService.assignSubstitute(501L, request);

        assertThat(response).isNotNull();
        assertThat(response.getTeacherId()).isEqualTo(2L);
        assertThat(response.getTeacherName()).isEqualTo("Cô Nguyễn Linh");
        assertThat(response.getOriginalTeacherId()).isEqualTo(1L);
        assertThat(response.getOriginalTeacherName()).isEqualTo("Thầy Phùng Long");
        assertThat(response.getIsSubstitute()).isTrue();

        verify(conflictValidator).validateTeacherAvailability(eq(2L), any(), any(), any(), eq(501L));
        verify(notificationService).notifySessionAdjustment(any(), eq("SUBSTITUTION"), eq("Thầy Long bận công tác đột xuất"));
    }

    @Test
    @DisplayName("Should reschedule session as MAKEUP successfully and notify students")
    void testRescheduleSession_Success() {
        when(scheduledSessionRepository.findById(501L)).thenReturn(Optional.of(session));
        when(classroomRepository.findById(10L)).thenReturn(Optional.of(classroom1));
        when(scheduledSessionRepository.save(any(ScheduledSession.class))).thenAnswer(i -> i.getArgument(0));

        LocalDate newDate = LocalDate.of(2026, 11, 22); // Sunday
        LocalTime newStart = LocalTime.of(8, 0);
        LocalTime newEnd = LocalTime.of(10, 0);

        RescheduleSessionRequest request = RescheduleSessionRequest.builder()
                .newDate(newDate)
                .newStartTime(newStart)
                .newEndTime(newEnd)
                .newClassroomId(10L)
                .reason("Học bù ca nghỉ Thứ 6")
                .build();

        ScheduledSessionResponse response = coordinationService.rescheduleSession(501L, request);

        assertThat(response).isNotNull();
        assertThat(response.getSessionDate()).isEqualTo(newDate);
        assertThat(response.getStartTime()).isEqualTo(newStart);
        assertThat(response.getEndTime()).isEqualTo(newEnd);
        assertThat(response.getSessionType()).isEqualTo(SessionType.MAKEUP);
        assertThat(response.getStatus()).isEqualTo(SessionStatus.SCHEDULED);

        verify(notificationService).notifySessionAdjustment(any(), eq("RESCHEDULE"), eq("Học bù ca nghỉ Thứ 6"));
    }

    @Test
    @DisplayName("Should cancel session with reason and notify students")
    void testCancelSession_Success() {
        when(scheduledSessionRepository.findById(501L)).thenReturn(Optional.of(session));
        when(scheduledSessionRepository.save(any(ScheduledSession.class))).thenAnswer(i -> i.getArgument(0));

        CancelSessionRequest request = CancelSessionRequest.builder()
                .reason("Nghỉ bão theo chỉ đạo sở giáo dục")
                .build();

        ScheduledSessionResponse response = coordinationService.cancelSession(501L, request);

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(SessionStatus.CANCELLED);

        verify(notificationService).notifySessionAdjustment(any(), eq("CANCEL"), eq("Nghỉ bão theo chỉ đạo sở giáo dục"));
    }

    @Test
    @DisplayName("Should throw exception when assigning substitute to completed session")
    void testAssignSubstitute_SessionCompleted_ThrowsException() {
        session.setStatus(SessionStatus.COMPLETED);
        when(scheduledSessionRepository.findById(501L)).thenReturn(Optional.of(session));

        AssignSubstituteRequest request = AssignSubstituteRequest.builder()
                .substituteTeacherId(2L)
                .build();

        assertThatThrownBy(() -> coordinationService.assignSubstitute(501L, request))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Không thể xếp dạy thay cho ca học đã kết thúc");
    }
}
