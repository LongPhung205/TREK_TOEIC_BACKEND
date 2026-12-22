package com.phungvanlong.trektoeic.live;

import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.exam.repository.ExamAttemptRepository;
import com.phungvanlong.trektoeic.exam.service.StudentExamService;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.LiveExamSession;
import com.phungvanlong.trektoeic.live.mapper.LiveMapper;
import com.phungvanlong.trektoeic.live.repository.LiveExamSessionRepository;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.service.LiveExamService;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LiveExamServiceTest {
    @Mock private LiveRoomRepository roomRepository;
    @Mock private ScheduledSessionRepository scheduledSessionRepository;
    @Mock private LiveExamSessionRepository sessionRepository;
    @Mock private CourseEnrollmentRepository enrollmentRepository;
    @Mock private ToeicTestRepository testRepository;
    @Mock private TestQuestionRepository testQuestionRepository;
    @Mock private ExamAttemptRepository attemptRepository;
    @Mock private StudentExamService studentExamService;
    @Mock private LiveMapper liveMapper;
    @InjectMocks private LiveExamService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enrolledStudentCanReadExamBeforeParticipantWebhookArrives() {
        authenticateStudent(42L);
        stubRoomAndClass();
        when(enrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(3L, 42L))
            .thenReturn(Optional.of(mock(CourseEnrollment.class)));
        when(sessionRepository.findFirstByRoomIdOrderByStartedAtDesc(7L)).thenReturn(Optional.empty());

        assertNull(service.getActive(7L));
    }

    @Test
    void studentOutsideClassCannotReadExam() {
        authenticateStudent(42L);
        stubRoomAndClass();
        when(enrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(3L, 42L))
            .thenReturn(Optional.empty());

        assertThrows(AppException.class, () -> service.getActive(7L));
    }

    @Test
    void enrolledStudentCanStartExamBeforeParticipantWebhookArrives() {
        authenticateStudent(42L);
        stubRoomAndClass();
        when(enrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(3L, 42L))
            .thenReturn(Optional.of(mock(CourseEnrollment.class)));
        LiveExamSession session = LiveExamSession.builder().id(15L).roomId(7L).build();
        when(sessionRepository.findById(15L)).thenReturn(Optional.of(session));
        AttemptStartResponse expected = mock(AttemptStartResponse.class);
        when(studentExamService.startLiveExamAttempt(session)).thenReturn(expected);

        assertSame(expected, service.start(7L, 15L));
    }

    private void authenticateStudent(Long userId) {
        UserPrincipal principal = UserPrincipal.create(userId, "student@example.com", RoleType.STUDENT);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private void stubRoomAndClass() {
        LiveRoom room = LiveRoom.builder().id(7L).sessionId(9L).hostUserId(11L).build();
        ScheduledSession session = ScheduledSession.builder()
            .courseClass(CourseClass.builder().id(3L).build()).build();
        when(roomRepository.findById(7L)).thenReturn(Optional.of(room));
        when(scheduledSessionRepository.findById(9L)).thenReturn(Optional.of(session));
    }
}
