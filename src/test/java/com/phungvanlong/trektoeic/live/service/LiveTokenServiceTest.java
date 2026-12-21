package com.phungvanlong.trektoeic.live.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.phungvanlong.trektoeic.live.dto.response.LiveTokenResponse;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.config.LiveKitConfig;
import com.phungvanlong.trektoeic.live.mapper.LiveMapper;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;


@ExtendWith(MockitoExtension.class)
class LiveTokenServiceTest {

    @Mock
    private LiveKitConfig liveKitConfig;

    @Mock
    private ScheduledSessionRepository sessionRepository;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private LiveRoomRepository liveRoomRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private LiveMapper liveMapper = new LiveMapper();

    @InjectMocks
    private LiveTokenService liveTokenService;

    private ScheduledSession mockSession;
    private Account teacherAccount;
    private CourseClass courseClass;

    @BeforeEach
    void setUp() {
        teacherAccount = Account.builder().id(101L).email("teacher@trektoeic.com").build();
        courseClass = CourseClass.builder().id(5L).classCode("TOEIC800_K10").build();
        mockSession = ScheduledSession.builder()
                .id(1L)
                .sessionNumber(1)
                .livekitRoomName("TOEIC800_K10-SESSION-1")
                .teacher(teacherAccount)
                .courseClass(courseClass)
                .build();

        lenient().when(liveKitConfig.getApiKey()).thenReturn("devkey");
        lenient().when(liveKitConfig.getApiSecret()).thenReturn("secretkey_livekit_trektoeic_2026");
        lenient().when(liveKitConfig.getUrl()).thenReturn("ws://localhost:7880");
    }

    @Test
    void generateToken_Teacher_HasPublishPermission() {
        when(accountRepository.findById(101L)).thenReturn(Optional.of(Account.builder()
                .id(101L).email("teacher@trektoeic.com")
                .role(Role.builder().roleCode(RoleType.TEACHER).build()).build()));
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(mockSession));
        when(liveRoomRepository.findBySessionId(1L)).thenReturn(Optional.of(
                LiveRoom.builder().id(10L).sessionId(1L).livekitRoomName("TOEIC800_K10-SESSION-1")
                        .hostUserId(101L).isOpen(true).build()
        ));
        when(userProfileRepository.findById(101L)).thenReturn(Optional.of(
                UserProfile.builder().accountId(101L).fullName("Teacher Nguyen").build()
        ));

        LiveTokenResponse response = liveTokenService.generateToken(1L, 101L);

        assertNotNull(response);
        assertNotNull(response.getToken());
        assertTrue(response.getIsHost());
        assertEquals("Teacher Nguyen", response.getParticipantName());
        assertEquals("TOEIC800_K10-SESSION-1", response.getRoomName());
        assertEquals("101", response.getParticipantIdentity());
    }

    @Test
    void generateToken_Student_HasPublishPermission() {
        Long studentId = 201L;
        when(accountRepository.findById(studentId)).thenReturn(Optional.of(Account.builder()
                .id(studentId).email("student@trektoeic.com")
                .role(Role.builder().roleCode(RoleType.STUDENT).build()).build()));
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(mockSession));
        when(enrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(5L, studentId))
                .thenReturn(Optional.of(CourseEnrollment.builder().id(1L).accountId(studentId).build()));
        when(liveRoomRepository.findBySessionId(1L)).thenReturn(Optional.of(
                LiveRoom.builder().id(10L).sessionId(1L).livekitRoomName("TOEIC800_K10-SESSION-1")
                        .hostUserId(101L).isOpen(true).build()
        ));
        when(userProfileRepository.findById(studentId)).thenReturn(Optional.of(
                UserProfile.builder().accountId(studentId).fullName("Student Le").build()
        ));

        LiveTokenResponse response = liveTokenService.generateToken(1L, studentId);

        assertNotNull(response);
        assertNotNull(response.getToken());
        assertFalse(response.getIsHost());
        assertEquals("Student Le", response.getParticipantName());
        assertEquals("TOEIC800_K10-SESSION-1", response.getRoomName());
        assertEquals("201", response.getParticipantIdentity());
    }

    @Test
    void generateToken_Admin_HasHostPermission() {
        Long adminId = 301L;
        Account adminAccount = Account.builder()
                .id(adminId)
                .email("admin@trektoeic.com")
                .role(Role.builder().roleCode(RoleType.ADMIN).build())
                .build();

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(mockSession));
        when(accountRepository.findById(adminId)).thenReturn(Optional.of(adminAccount));
        when(liveRoomRepository.findBySessionId(1L)).thenReturn(Optional.of(
                LiveRoom.builder().id(10L).sessionId(1L).livekitRoomName("TOEIC800_K10-SESSION-1").hostUserId(101L).build()
        ));
        when(userProfileRepository.findById(adminId)).thenReturn(Optional.of(
                UserProfile.builder().accountId(adminId).fullName("Admin User").build()
        ));

        LiveTokenResponse response = liveTokenService.generateToken(1L, adminId);

        assertNotNull(response);
        assertNotNull(response.getToken());
        assertTrue(response.getIsHost());
        assertEquals("Admin User", response.getParticipantName());
        assertEquals("TOEIC800_K10-SESSION-1", response.getRoomName());
        assertEquals("301", response.getParticipantIdentity());
    }

    @Test
    void generateToken_UnauthorizedUser_ThrowsException() {
        Long unauthorizedUserId = 999L;
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(mockSession));
        when(accountRepository.findById(unauthorizedUserId)).thenReturn(Optional.empty());

        assertThrows(AppException.class, () -> liveTokenService.generateToken(1L, unauthorizedUserId));
    }
}

