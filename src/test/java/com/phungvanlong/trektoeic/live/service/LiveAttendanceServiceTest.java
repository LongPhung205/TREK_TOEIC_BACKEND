package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.ArgumentCaptor;

@ExtendWith(MockitoExtension.class)
class LiveAttendanceServiceTest {

    @Mock
    private RoomParticipantRepository participantRepository;

    @Mock
    private ClassAttendanceRepository attendanceRepository;

    @Mock
    private ScheduledSessionRepository sessionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @InjectMocks
    private LiveAttendanceService liveAttendanceService;

    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        start = LocalDateTime.of(2026, 11, 10, 19, 0);
        end = LocalDateTime.of(2026, 11, 10, 20, 30); // 90 min = 5400s
    }

    @Test
    void finalizeRoomAttendance_UpsertClassAttendance() {
        CourseClass courseClass = CourseClass.builder().id(5L).build();
        ScheduledSession session = ScheduledSession.builder()
                .id(1L)
                .sessionNumber(1)
                .sessionDate(LocalDate.of(2026, 11, 10))
                .startTime(LocalTime.of(19, 0))
                .endTime(LocalTime.of(20, 30))
                .courseClass(courseClass)
                .build();

        LiveRoom room = LiveRoom.builder()
                .id(10L)
                .sessionId(1L)
                .livekitRoomName("TOEIC800_K10-SESSION-1")
                .hostUserId(101L)
                .build();

        RoomParticipant participant = RoomParticipant.builder()
                .id(100L)
                .roomId(10L)
                .userId(201L)
                .role("STUDENT")
                .firstJoinTime(start.plusMinutes(5))
                .lastLeaveTime(end)
                .totalDurationSeconds(5000)
                .attendanceStatus("PRESENT")
                .build();

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(participantRepository.findByRoomIdAndRole(10L, "STUDENT")).thenReturn(List.of(participant));
        when(attendanceRepository.findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(5L, 201L, 1))
                .thenReturn(Optional.empty());
        when(accountRepository.findById(201L)).thenReturn(Optional.of(Account.builder().id(201L).build()));
        when(enrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(5L, EnrollmentStatus.PAID))
                .thenReturn(List.of(CourseEnrollment.builder().accountId(201L).build(),
                        CourseEnrollment.builder().accountId(202L).build()));
        when(attendanceRepository.findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(5L, 202L, 1))
                .thenReturn(Optional.empty());
        when(accountRepository.findById(202L)).thenReturn(Optional.of(Account.builder().id(202L).build()));
        when(enrollmentRepository.findByCourseClassIdAndIsDeletedFalse(5L)).thenReturn(List.of());

        liveAttendanceService.finalizeRoomAttendance(room);

        ArgumentCaptor<ClassAttendance> saved = ArgumentCaptor.forClass(ClassAttendance.class);
        verify(attendanceRepository, times(2)).save(saved.capture());
        assertEquals(AttendanceStatus.PRESENT, saved.getAllValues().get(0).getStatus());
        assertEquals(AttendanceStatus.ABSENT_UNEXCUSED, saved.getAllValues().get(1).getStatus());
        verify(participantRepository, times(1)).save(participant);
        assertEquals("PRESENT", participant.getAttendanceStatus());
    }

    @Test
    void recordStudentJoin_MarksPresentImmediately() {
        ScheduledSession session = ScheduledSession.builder().id(1L).sessionNumber(1)
                .sessionDate(LocalDate.of(2026, 11, 10))
                .courseClass(CourseClass.builder().id(5L).build()).build();
        LiveRoom room = LiveRoom.builder().id(10L).sessionId(1L).build();
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(attendanceRepository.findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(5L, 201L, 1))
                .thenReturn(Optional.empty());
        when(accountRepository.findById(201L)).thenReturn(Optional.of(Account.builder().id(201L).build()));

        liveAttendanceService.recordStudentJoin(room, 201L);

        ArgumentCaptor<ClassAttendance> saved = ArgumentCaptor.forClass(ClassAttendance.class);
        verify(attendanceRepository).save(saved.capture());
        assertEquals(AttendanceStatus.PRESENT, saved.getValue().getStatus());
        assertEquals("ONLINE", saved.getValue().getAttendanceType());
    }
}

