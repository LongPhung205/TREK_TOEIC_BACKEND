package com.phungvanlong.trektoeic.live.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.live.dto.response.LiveParticipantAuditItemResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveSessionSummaryResponse;
import com.phungvanlong.trektoeic.live.dto.response.RoomRecordingResponse;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import com.phungvanlong.trektoeic.live.entity.RoomRecording;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.dto.request.UpdateLiveAttendanceRequest;
import com.phungvanlong.trektoeic.live.mapper.LiveMapper;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.RoomChatMessageRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import com.phungvanlong.trektoeic.live.repository.RoomRecordingRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import io.livekit.server.RoomServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import retrofit2.Call;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;


@ExtendWith(MockitoExtension.class)
class LiveRoomServiceTest {

    @Mock
    private LiveRoomRepository liveRoomRepository;

    @Mock
    private RoomParticipantRepository participantRepository;

    @Mock
    private RoomChatMessageRepository chatMessageRepository;

    @Mock
    private RoomRecordingRepository roomRecordingRepository;

    @Mock
    private ScheduledSessionRepository sessionRepository;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private ClassAttendanceRepository classAttendanceRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private LiveWhiteboardService whiteboardService;

    @Mock
    private LiveAttendanceService liveAttendanceService;

    @Mock
    private LiveAttendanceExcelExportService excelExportService;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private RoomServiceClient roomServiceClient;

    @Spy
    private LiveMapper liveMapper = new LiveMapper();

    @InjectMocks
    private LiveRoomService liveRoomService;

    private LiveRoom room;
    private ScheduledSession session;
    private CourseClass courseClass;
    private Account teacherAccount;

    @BeforeEach
    void setUp() {
        UserPrincipal principal = UserPrincipal.create(10L, "teacher1@trektoeic.com", RoleType.TEACHER);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        teacherAccount = Account.builder()
                .id(10L)
                .email("teacher1@trektoeic.com")
                .build();

        courseClass = CourseClass.builder()
                .id(1L)
                .classCode("TOEIC800_K10")
                .className("TOEIC 800+ K10")
                .teacher(teacherAccount)
                .build();

        session = ScheduledSession.builder()
                .id(100L)
                .courseClass(courseClass)
                .sessionNumber(1)
                .sessionDate(LocalDate.now())
                .startTime(LocalTime.of(19, 0))
                .endTime(LocalTime.of(20, 30))
                .teacher(teacherAccount)
                .status(SessionStatus.SCHEDULED)
                .build();

        room = LiveRoom.builder()
                .id(1L)
                .sessionId(100L)
                .livekitRoomName("session_100")
                .hostUserId(10L)
                .isLocked(false)
                .isRecording(false)
                .activeFeature("NONE")
                .build();
    }

    @org.junit.jupiter.api.AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("endRoom - Success when called by host teacher")
    void endRoom_Success() throws Exception {
        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));

        @SuppressWarnings("unchecked")
        Call<Void> deleteRoomCall = mock(Call.class);
        when(roomServiceClient.deleteRoom("session_100")).thenReturn(deleteRoomCall);

        LiveSessionSummaryResponse summary = liveRoomService.endRoom(1L, 10L);

        assertNotNull(summary);
        assertTrue(room.getIsLocked());
        assertEquals(SessionStatus.COMPLETED, session.getStatus());
        verify(liveAttendanceService).finalizeRoomAttendance(room);
        verify(liveRoomRepository).save(room);
        verify(sessionRepository).save(session);
        verify(deleteRoomCall).execute();
    }

    @Test
    @DisplayName("endRoom - Throws ACCESS_DENIED when called by student")
    void endRoom_Forbidden_WhenNotHost() {
        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));

        AppException ex = assertThrows(AppException.class, () ->
                liveRoomService.endRoom(1L, 999L));

        assertEquals(ErrorCode.ACCESS_DENIED, ex.getErrorCode());
    }

    @Test
    @DisplayName("muteAll - Dispatches mute message to LiveKit room")
    void muteAll_Success() throws Exception {
        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));

        @SuppressWarnings("unchecked")
        Call<Void> sendDataCall = mock(Call.class);
        when(roomServiceClient.sendData(eq("session_100"), any(), any(), any(), any(), eq("system")))
                .thenReturn(sendDataCall);

        liveRoomService.muteAll(1L, 10L);

        verify(sendDataCall).execute();
    }

    @Test
    @DisplayName("kickParticipant - Successfully removes participant via LiveKit client")
    void kickParticipant_Success() throws Exception {
        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));

        @SuppressWarnings("unchecked")
        Call<Void> kickCall = mock(Call.class);
        when(roomServiceClient.removeParticipant("session_100", "201")).thenReturn(kickCall);

        liveRoomService.kickParticipant(1L, 10L, "201");

        verify(kickCall).execute();
    }

    @Test
    @DisplayName("uploadRecording - Uploads file to MinIO and saves recording metadata")
    void uploadRecording_Success() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "lesson1.webm", "video/webm", new byte[]{1, 2, 3, 4}
        );

        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(fileStorageService.uploadFile("recordings", file)).thenReturn("http://minio/recordings/lesson1.webm");
        when(roomRecordingRepository.save(any(RoomRecording.class))).thenAnswer(inv -> {
            RoomRecording r = inv.getArgument(0);
            r.setId(10L);
            return r;
        });

        RoomRecordingResponse res = liveRoomService.uploadRecording(1L, 10L, file, 3600);

        assertNotNull(res);
        assertEquals(10L, res.getId());
        assertEquals("http://minio/recordings/lesson1.webm", res.getFileUrl());
        assertEquals(3600, res.getDurationSeconds());
        assertTrue(room.getIsRecording());
    }

    @Test
    @DisplayName("getSessionSummary - Aggregates students, counts and rates")
    void getSessionSummary_Success() {
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(liveRoomRepository.findBySessionId(100L)).thenReturn(Optional.of(room));

        CourseEnrollment enrollment1 = CourseEnrollment.builder()
                .accountId(201L)
                .studentName("Nguyen Van A")
                .studentEmail("a@test.com")
                .build();

        RoomParticipant p1 = RoomParticipant.builder()
                .id(5L)
                .userId(201L)
                .role("STUDENT")
                .firstJoinTime(LocalDateTime.now().minusMinutes(80))
                .lastLeaveTime(LocalDateTime.now())
                .totalDurationSeconds(4800)
                .attendanceStatus("PRESENT")
                .build();

        when(enrollmentRepository.findByCourseClassIdAndIsDeletedFalse(1L)).thenReturn(List.of(enrollment1));
        when(participantRepository.findByRoomId(1L)).thenReturn(List.of(p1));
        when(roomRecordingRepository.findByRoomIdOrderByCreatedAtDesc(1L)).thenReturn(Collections.emptyList());

        LiveSessionSummaryResponse summary = liveRoomService.getSessionSummary(100L);

        assertNotNull(summary);
        assertEquals(1, summary.getTotalEnrolled());
        assertEquals(1, summary.getPresentCount());
        assertEquals(0, summary.getAbsentCount());
        assertEquals(100.0, summary.getAttendanceRate());
        assertEquals(1, summary.getParticipants().size());
        assertEquals("PRESENT", summary.getParticipants().get(0).getAttendanceStatus());
    }

    @Test
    @DisplayName("updateParticipantAttendance - Successfully updates status and syncs with ClassAttendance")
    void updateParticipantAttendance_Success() {
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));

        RoomParticipant p = RoomParticipant.builder()
                .id(5L)
                .userId(201L)
                .attendanceStatus("ABSENT")
                .build();

        ClassAttendance ca = ClassAttendance.builder()
                .id(20L)
                .status(AttendanceStatus.ABSENT_UNEXCUSED)
                .build();

        when(participantRepository.findById(5L)).thenReturn(Optional.of(p));
        when(participantRepository.save(any(RoomParticipant.class))).thenAnswer(inv -> inv.getArgument(0));
        when(classAttendanceRepository.findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(1L, 201L, 1))
                .thenReturn(Optional.of(ca));

        UpdateLiveAttendanceRequest req = UpdateLiveAttendanceRequest.builder()
                .participantId(5L)
                .status("PRESENT")
                .note("Học viên vào trễ do mất điện")
                .build();

        LiveParticipantAuditItemResponse item = liveRoomService.updateParticipantAttendance(100L, 10L, req);

        assertNotNull(item);
        assertEquals("PRESENT", p.getAttendanceStatus());
        assertEquals("Học viên vào trễ do mất điện", p.getNote());
        assertEquals(AttendanceStatus.PRESENT, ca.getStatus());
        verify(participantRepository).save(p);
        verify(classAttendanceRepository).save(ca);
    }

    @Test
    @DisplayName("exportAttendanceSummary - Calls ExcelExportService and returns non-empty byte array")
    void exportAttendanceSummary_Success() {
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(liveRoomRepository.findBySessionId(100L)).thenReturn(Optional.of(room));
        when(enrollmentRepository.findByCourseClassIdAndIsDeletedFalse(1L)).thenReturn(Collections.emptyList());
        when(participantRepository.findByRoomId(1L)).thenReturn(Collections.emptyList());
        when(excelExportService.exportSessionAttendance(any(LiveSessionSummaryResponse.class)))
                .thenReturn(new byte[]{50, 51, 52});

        byte[] result = liveRoomService.exportAttendanceSummary(100L);

        assertNotNull(result);
        assertTrue(result.length > 0);
        verify(excelExportService).exportSessionAttendance(any(LiveSessionSummaryResponse.class));
    }

    @Test
    @DisplayName("getActiveSessionForClass - Prioritizes today session")
    void getActiveSessionForClass_TodaySession() {
        ScheduledSession s1 = ScheduledSession.builder()
                .id(101L)
                .courseClass(courseClass)
                .sessionNumber(1)
                .sessionDate(LocalDate.now())
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(20, 0))
                .status(SessionStatus.SCHEDULED)
                .build();

        when(sessionRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(1L))
                .thenReturn(List.of(s1));

        var response = liveRoomService.getActiveSessionForClass(1L);

        assertNotNull(response);
        assertEquals(101L, response.getId());
        assertEquals(1, response.getSessionNumber());
    }

    @Test
    @DisplayName("getActiveSessionForClass - Fallback to upcoming scheduled session when none today")
    void getActiveSessionForClass_UpcomingSession() {
        ScheduledSession s1 = ScheduledSession.builder()
                .id(102L)
                .courseClass(courseClass)
                .sessionNumber(2)
                .sessionDate(LocalDate.now().plusDays(2))
                .startTime(LocalTime.of(18, 0))
                .endTime(LocalTime.of(20, 0))
                .status(SessionStatus.SCHEDULED)
                .build();

        when(sessionRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(1L))
                .thenReturn(List.of(s1));

        var response = liveRoomService.getActiveSessionForClass(1L);

        assertNotNull(response);
        assertEquals(102L, response.getId());
        assertEquals(2, response.getSessionNumber());
    }

    @Test
    @DisplayName("getActiveSessionForClass - Throws exception when class has no sessions")
    void getActiveSessionForClass_NotFound() {
        when(sessionRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(99L))
                .thenReturn(Collections.emptyList());

        assertThrows(AppException.class, () -> liveRoomService.getActiveSessionForClass(99L));
    }

    @Test
    @DisplayName("reopenSession - Unlocks room and resets session to SCHEDULED")
    void reopenSession_Success() {
        ScheduledSession s = ScheduledSession.builder()
                .id(100L)
                .teacher(teacherAccount)
                .status(SessionStatus.COMPLETED)
                .livekitRoomName("TEST-ROOM")
                .build();

        LiveRoom r = LiveRoom.builder()
                .id(1L)
                .sessionId(100L)
                .hostUserId(10L)
                .isLocked(true)
                .build();

        when(sessionRepository.findById(100L)).thenReturn(Optional.of(s));
        when(liveRoomRepository.findBySessionId(100L)).thenReturn(Optional.of(r));
        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(r));

        var state = liveRoomService.reopenSession(100L, 10L);

        assertNotNull(state);
        assertEquals(SessionStatus.SCHEDULED, s.getStatus());
        assertFalse(r.getIsLocked());
        verify(sessionRepository).save(s);
        verify(liveRoomRepository).save(r);
    }

    @Test
    @DisplayName("reopenSession - Throws ACCESS_DENIED for unauthorized user")
    void reopenSession_AccessDenied() {
        ScheduledSession s = ScheduledSession.builder()
                .id(100L)
                .teacher(teacherAccount)
                .status(SessionStatus.COMPLETED)
                .build();

        when(sessionRepository.findById(100L)).thenReturn(Optional.of(s));

        assertThrows(AppException.class, () -> liveRoomService.reopenSession(100L, 999L));
    }

    @Test
    @DisplayName("getClassSessions - Returns mapped ScheduledSessionResponse list")
    void getClassSessions_Success() {
        ScheduledSession s1 = ScheduledSession.builder()
                .id(101L)
                .sessionNumber(1)
                .sessionDate(LocalDate.now().minusDays(2))
                .startTime(LocalTime.of(19, 0))
                .endTime(LocalTime.of(21, 0))
                .status(SessionStatus.COMPLETED)
                .courseClass(courseClass)
                .teacher(teacherAccount)
                .build();
        ScheduledSession s2 = ScheduledSession.builder()
                .id(102L)
                .sessionNumber(2)
                .sessionDate(LocalDate.now().plusDays(2))
                .startTime(LocalTime.of(19, 0))
                .endTime(LocalTime.of(21, 0))
                .status(SessionStatus.SCHEDULED)
                .courseClass(courseClass)
                .teacher(teacherAccount)
                .build();

        when(sessionRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(1L))
                .thenReturn(List.of(s1, s2));

        var list = liveRoomService.getClassSessions(1L);

        assertEquals(2, list.size());
        assertEquals(1, list.get(0).getSessionNumber());
        assertEquals(SessionStatus.COMPLETED, list.get(0).getStatus());
        assertEquals(2, list.get(1).getSessionNumber());
        assertEquals(SessionStatus.SCHEDULED, list.get(1).getStatus());
    }

    @Test
    @DisplayName("getSessionByClassAndNumber - Returns target session by number")
    void getSessionByClassAndNumber_Success() {
        ScheduledSession s1 = ScheduledSession.builder()
                .id(101L)
                .sessionNumber(1)
                .sessionDate(LocalDate.now())
                .startTime(LocalTime.of(19, 0))
                .endTime(LocalTime.of(21, 0))
                .status(SessionStatus.SCHEDULED)
                .courseClass(courseClass)
                .teacher(teacherAccount)
                .build();

        when(sessionRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(1L))
                .thenReturn(List.of(s1));

        var res = liveRoomService.getSessionByClassAndNumber(1L, 1);

        assertNotNull(res);
        assertEquals(101L, res.getId());
        assertEquals(1, res.getSessionNumber());
    }
}
