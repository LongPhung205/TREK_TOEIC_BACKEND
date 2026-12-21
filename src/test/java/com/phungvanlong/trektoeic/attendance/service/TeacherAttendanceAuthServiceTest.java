package com.phungvanlong.trektoeic.attendance.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftType;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.dto.request.CheckOutRequest;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceAdjustmentRepository;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceRecordRepository;
import com.phungvanlong.trektoeic.attendance.repository.TeachingShiftRepository;
import com.phungvanlong.trektoeic.attendance.service.impl.TeacherAttendanceAuthServiceImpl;
import com.phungvanlong.trektoeic.attendance.service.impl.TeachingShiftSyncService;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.attendance.mapper.AttendanceMapper;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnAssertionResult;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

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

    @Spy
    private AttendanceMapper attendanceMapper = org.mapstruct.factory.Mappers.getMapper(AttendanceMapper.class);

    @Mock
    private TeachingShiftSyncService teachingShiftSyncService;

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
        verify(teachingShiftSyncService).syncIfAbsent(session, 102L);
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
        verify(teachingShiftSyncService).syncIfAbsent(session, 102L);
        verify(shiftRepository, never()).save(any(TeachingShift.class));
        assertEquals(1, result.size());
    }

    @Test
    void testCheckOut_WhenNotUserVerified_ThrowsException() {
        // Arrange
        Long teacherId = 102L;
        Long shiftId = 1L;
        CheckOutRequest request = CheckOutRequest.builder()
                .shiftId(shiftId)
                .latitude(20.986348)
                .longitude(105.777577)
                .credentialJson("{\"id\":\"cred1\"}")
                .build();

        TeachingShift shift = TeachingShift.builder()
                .id(shiftId)
                .teacher(teacher)
                .campus(campus)
                .scheduledStartTime(LocalDateTime.now().minusHours(2))
                .scheduledEndTime(LocalDateTime.now())
                .build();

        AttendanceRecord record = AttendanceRecord.builder()
                .id(10L)
                .shift(shift)
                .teacher(teacher)
                .campus(campus)
                .checkInTime(LocalDateTime.now().minusHours(2))
                .build();

        when(shiftRepository.findByIdAndTeacherIdWithLock(shiftId, teacherId))
                .thenReturn(Optional.of(shift));
        when(attendanceRecordRepository.findByShiftId(shiftId))
                .thenReturn(Optional.of(record));

        WebAuthnAssertionResult assertionResult = WebAuthnAssertionResult.builder()
                .userVerified(false)
                .build();
        when(webAuthnService.finishAssertion(eq(teacherId), any()))
                .thenReturn(assertionResult);

        // Act & Assert
        AppException ex = assertThrows(AppException.class, () -> service.checkOut(teacherId, request, "127.0.0.1"));
        assertEquals(ErrorCode.WEBAUTHN_ASSERTION_FAILED, ex.getErrorCode());
    }

    @Test
    void testCheckOut_WhenOutOfGeofence_ThrowsException() {
        // Arrange
        Long teacherId = 102L;
        Long shiftId = 1L;
        // Far away coordinates (e.g. 5000m away)
        CheckOutRequest request = CheckOutRequest.builder()
                .shiftId(shiftId)
                .latitude(21.050000)
                .longitude(105.800000)
                .credentialJson("{\"id\":\"cred1\"}")
                .build();

        TeachingShift shift = TeachingShift.builder()
                .id(shiftId)
                .teacher(teacher)
                .campus(campus)
                .scheduledStartTime(LocalDateTime.now().minusHours(2))
                .scheduledEndTime(LocalDateTime.now())
                .build();

        AttendanceRecord record = AttendanceRecord.builder()
                .id(10L)
                .shift(shift)
                .teacher(teacher)
                .campus(campus)
                .checkInTime(LocalDateTime.now().minusHours(2))
                .build();

        when(shiftRepository.findByIdAndTeacherIdWithLock(shiftId, teacherId))
                .thenReturn(Optional.of(shift));
        when(attendanceRecordRepository.findByShiftId(shiftId))
                .thenReturn(Optional.of(record));

        WebAuthnAssertionResult assertionResult = WebAuthnAssertionResult.builder()
                .userVerified(true)
                .credentialDbId(55L)
                .build();
        when(webAuthnService.finishAssertion(eq(teacherId), any()))
                .thenReturn(assertionResult);
        when(credentialRepository.findById(55L))
                .thenReturn(Optional.of(WebAuthnCredential.builder().id(55L).build()));

        // Act & Assert
        AppException ex = assertThrows(AppException.class, () -> service.checkOut(teacherId, request, "127.0.0.1"));
        assertEquals(ErrorCode.ATTENDANCE_OUT_OF_GEOFENCE, ex.getErrorCode());
    }

    @Test
    void testCheckOut_Success_CalculatesActualHoursAndPreservesLateStatus() {
        // Arrange
        Long teacherId = 102L;
        Long shiftId = 1L;
        CheckOutRequest request = CheckOutRequest.builder()
                .shiftId(shiftId)
                .latitude(20.986348)
                .longitude(105.777577)
                .credentialJson("{\"id\":\"cred1\"}")
                .build();

        TeachingShift shift = TeachingShift.builder()
                .id(shiftId)
                .teacher(teacher)
                .campus(campus)
                .scheduledStartTime(LocalDateTime.now().minusHours(2))
                .scheduledEndTime(LocalDateTime.now().plusMinutes(30))
                .build();

        AttendanceRecord record = AttendanceRecord.builder()
                .id(10L)
                .shift(shift)
                .teacher(teacher)
                .campus(campus)
                .checkInTime(LocalDateTime.now().minusHours(2))
                .attendanceStatus(AttendanceRecordStatus.LATE)
                .build();

        when(shiftRepository.findByIdAndTeacherIdWithLock(shiftId, teacherId))
                .thenReturn(Optional.of(shift));
        when(attendanceRecordRepository.findByShiftId(shiftId))
                .thenReturn(Optional.of(record));

        WebAuthnAssertionResult assertionResult = WebAuthnAssertionResult.builder()
                .userVerified(true)
                .credentialDbId(55L)
                .build();
        when(webAuthnService.finishAssertion(eq(teacherId), any()))
                .thenReturn(assertionResult);
        when(credentialRepository.findById(55L))
                .thenReturn(Optional.of(WebAuthnCredential.builder().id(55L).build()));
        when(attendanceRecordRepository.save(any(AttendanceRecord.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        // Act
        AttendanceRecordDetailResponse response = service.checkOut(teacherId, request, "127.0.0.1");

        // Assert
        assertNotNull(response);
        assertEquals(AttendanceRecordStatus.LATE, record.getAttendanceStatus());
        assertTrue(record.getNote().contains("Giảng viên đi muộn và về sớm"));
        assertEquals(ShiftStatus.COMPLETED, shift.getShiftStatus());
    }
}
