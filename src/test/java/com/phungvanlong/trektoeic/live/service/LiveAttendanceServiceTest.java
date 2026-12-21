package com.phungvanlong.trektoeic.live.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.only;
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
    void classifyAttendance_Present_RateAbove80() {
        // Attended 5000s (>90%), joined at 19:02, left at 20:30
        AttendanceStatus status = liveAttendanceService.classifyAttendanceStatus(
                5000, 5400,
                start.plusMinutes(2),
                end,
                start, end
        );
        assertEquals(AttendanceStatus.PRESENT, status);
    }

    @Test
    void classifyAttendance_Late_JoinedAfter15Min() {
        // Attended 4000s, joined at 19:20 (>15 min late), left at 20:30
        AttendanceStatus status = liveAttendanceService.classifyAttendanceStatus(
                4000, 5400,
                start.plusMinutes(20),
                end,
                start, end
        );
        assertEquals(AttendanceStatus.LATE, status);
    }

    @Test
    void classifyAttendance_LeftEarly_LeftBefore15MinEnd() {
        // Attended 3600s, joined on time at 19:00, left at 20:10 (20 min before end)
        AttendanceStatus status = liveAttendanceService.classifyAttendanceStatus(
                3600, 5400,
                start,
                end.minusMinutes(20),
                start, end
        );
        assertEquals(AttendanceStatus.LEFT_EARLY, status);
    }

    @Test
    void classifyAttendance_Absent_RateBelow30() {
        // Attended only 600s out of 5400s (<30%)
        AttendanceStatus status = liveAttendanceService.classifyAttendanceStatus(
                600, 5400,
                start, end,
                start, end
        );
        assertEquals(AttendanceStatus.ABSENT_UNEXCUSED, status);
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
        when(enrollmentRepository.findByCourseClassIdAndIsDeletedFalse(5L)).thenReturn(List.of());

        liveAttendanceService.finalizeRoomAttendance(room);

        verify(attendanceRepository, times(1)).save(any(ClassAttendance.class));
        verify(participantRepository, times(1)).save(participant);
        assertEquals("PRESENT", participant.getAttendanceStatus());
    }
}

