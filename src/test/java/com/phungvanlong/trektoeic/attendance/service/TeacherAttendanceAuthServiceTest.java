package com.phungvanlong.trektoeic.attendance.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;
import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import com.phungvanlong.trektoeic.attendance.enums.ShiftStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftType;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceAdjustmentRepository;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceRecordRepository;
import com.phungvanlong.trektoeic.attendance.repository.TeachingShiftRepository;
import com.phungvanlong.trektoeic.attendance.service.impl.TeacherAttendanceAuthServiceImpl;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.attendance.mapper.AttendanceMapper;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.repository.CampusRepository;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.webauthn.repository.WebAuthnCredentialRepository;
import com.phungvanlong.trektoeic.webauthn.service.WebAuthnService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TeacherAttendanceAuthServiceTest {

    @Mock
    private TeachingShiftRepository shiftRepository;

    @Mock
    private AttendanceRecordRepository attendanceRecordRepository;

    @Mock
    private AttendanceAdjustmentRepository adjustmentRepository;

    @Mock
    private WebAuthnCredentialRepository credentialRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private WebAuthnService webAuthnService;

    @Mock
    private ScheduledSessionRepository scheduledSessionRepository;

    @Mock
    private CampusRepository campusRepository;

    @Spy
    private AttendanceMapper attendanceMapper = new AttendanceMapper();

    @InjectMocks
    private TeacherAttendanceAuthServiceImpl service;

    private Account teacher;
    private CampusEntity campus;
    private Classroom classroom;
    private CourseClass courseClass;
    private ScheduledSession session;

    @BeforeEach
    void setUp() {
        teacher = Account.builder()
                .id(102L)
                .email("teacher.yen@trektoeic.com")
                .userProfile(UserProfile.builder().fullName("Cô Hoàng Yến").build())
                .build();

        campus = CampusEntity.builder()
                .id(2L)
                .code("BACH_KHOA")
                .name("Cơ sở Bách Khoa")
                .latitude(20.986348)
                .longitude(105.777577)
                .geofenceRadiusMeters(50)
                .build();

        classroom = Classroom.builder()
                .id(3L)
                .code("BK-P301")
                .campus("BACH_KHOA")
                .build();

        courseClass = CourseClass.builder()
                .id(4L)
                .classCode("TOEIC-650-K18")
                .className("Luyện thi TOEIC 650+ K18")
                .build();

        session = ScheduledSession.builder()
                .id(974L)
                .courseClass(courseClass)
                .sessionNumber(2)
                .sessionDate(LocalDate.now())
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(19, 30))
                .classroom(classroom)
                .teacher(teacher)
                .sessionType(SessionType.REGULAR)
                .status(SessionStatus.SCHEDULED)
                .build();
    }

    @Test
    void testGetTodayShifts_AutoSyncsFromScheduledSessions() {
        // Arrange
        LocalDate today = LocalDate.now();
        when(scheduledSessionRepository.findTeacherSessionsBetween(eq(102L), eq(today), eq(today)))
                .thenReturn(List.of(session));
        when(shiftRepository.existsByClassSessionIdAndIsDeletedFalse(974L))
                .thenReturn(false);
        when(campusRepository.findByCodeAndIsDeletedFalse("BACH_KHOA"))
                .thenReturn(Optional.of(campus));

        TeachingShift savedShift = TeachingShift.builder()
                .id(1L)
                .shiftCode("SFT-20261119-102-974")
                .classSession(session)
                .teacher(teacher)
                .campus(campus)
                .roomName("BK-P301")
                .scheduledStartTime(LocalDateTime.of(today, LocalTime.of(18, 0)))
                .scheduledEndTime(LocalDateTime.of(today, LocalTime.of(19, 30)))
                .shiftType(ShiftType.OFFLINE)
                .shiftStatus(ShiftStatus.SCHEDULED)
                .build();

        when(shiftRepository.findByTeacherIdAndScheduledStartTimeBetweenAndIsDeletedFalseOrderByScheduledStartTimeAsc(
                eq(102L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(savedShift));
        when(attendanceRecordRepository.findByShiftId(1L))
                .thenReturn(Optional.empty());

        // Act
        List<TeachingShiftResponse> result = service.getTodayShifts(102L);

        // Assert
        verify(shiftRepository).save(any(TeachingShift.class));
        assertNotNull(result);
        assertEquals(1, result.size());

        TeachingShiftResponse resp = result.get(0);
        assertEquals("SFT-20261119-102-974", resp.getShiftCode());
        assertEquals("Cơ sở Bách Khoa", resp.getCampusName());
        assertEquals("BK-P301", resp.getRoomName());
        assertEquals(4L, resp.getClassId());
        assertEquals("TOEIC-650-K18", resp.getClassCode());
        assertEquals(2, resp.getSessionNumber());
    }

    @Test
    void testGetTodayShifts_AlreadyExists_DoesNotResave() {
        // Arrange
        LocalDate today = LocalDate.now();
        when(scheduledSessionRepository.findTeacherSessionsBetween(eq(102L), eq(today), eq(today)))
                .thenReturn(List.of(session));
        when(shiftRepository.existsByClassSessionIdAndIsDeletedFalse(974L))
                .thenReturn(true);

        TeachingShift existingShift = TeachingShift.builder()
                .id(1L)
                .shiftCode("SFT-20261119-102-974")
                .classSession(session)
                .teacher(teacher)
                .campus(campus)
                .roomName("BK-P301")
                .scheduledStartTime(LocalDateTime.of(today, LocalTime.of(18, 0)))
                .scheduledEndTime(LocalDateTime.of(today, LocalTime.of(19, 30)))
                .shiftType(ShiftType.OFFLINE)
                .shiftStatus(ShiftStatus.SCHEDULED)
                .build();

        when(shiftRepository.findByTeacherIdAndScheduledStartTimeBetweenAndIsDeletedFalseOrderByScheduledStartTimeAsc(
                eq(102L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(existingShift));

        // Act
        List<TeachingShiftResponse> result = service.getTodayShifts(102L);

        // Assert
        verify(shiftRepository, never()).save(any(TeachingShift.class));
        assertEquals(1, result.size());
    }
}
