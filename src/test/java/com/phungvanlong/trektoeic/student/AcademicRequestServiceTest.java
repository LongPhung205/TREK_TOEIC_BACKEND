package com.phungvanlong.trektoeic.student;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.service.ClassRegistrationWindow;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.student.dto.request.ApproveTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.CreateClassTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.CreateSuspensionRequest;
import com.phungvanlong.trektoeic.student.dto.request.ResumeStudyRequest;
import com.phungvanlong.trektoeic.student.dto.response.ClassTransferResponse;
import com.phungvanlong.trektoeic.student.dto.response.StudentSuspensionResponse;
import com.phungvanlong.trektoeic.student.dto.response.SuggestedClassForResumeDto;
import com.phungvanlong.trektoeic.student.entity.StudentClassTransfer;
import com.phungvanlong.trektoeic.student.entity.StudentSuspension;
import com.phungvanlong.trektoeic.student.enums.SuspensionStatus;
import com.phungvanlong.trektoeic.student.enums.TransferStatus;
import com.phungvanlong.trektoeic.student.mapper.StudentMapper;
import com.phungvanlong.trektoeic.student.repository.StudentClassTransferRepository;
import com.phungvanlong.trektoeic.student.repository.StudentSuspensionRepository;
import com.phungvanlong.trektoeic.student.service.impl.AcademicRequestServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class AcademicRequestServiceTest {

    @Mock
    private StudentClassTransferRepository transferRepository;

    @Mock
    private StudentSuspensionRepository suspensionRepository;

    @Mock
    private CourseClassRepository classRepository;

    @Mock
    private ClassRegistrationWindow registrationWindow;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private ScheduledSessionRepository scheduledSessionRepository;

    @Spy
    private StudentMapper studentMapper = org.mapstruct.factory.Mappers.getMapper(StudentMapper.class);

    @InjectMocks
    private AcademicRequestServiceImpl service;

    @BeforeEach
    void setUpRegistrationWindow() {
        lenient().when(registrationWindow.statusAfterSeatRelease(any(), any())).thenAnswer(invocation -> {
            ClassStatus status = invocation.getArgument(0);
            return status == ClassStatus.FULL ? ClassStatus.OPEN : status;
        });
    }

    private Account student;
    private Account admin;
    private Course course;
    private CourseClass fromClass;
    private CourseClass toClass;

    @BeforeEach
    void setUp() {
        student = Account.builder()
                .id(100L)
                .email("student@test.com")
                .userProfile(UserProfile.builder().fullName("Nguyen Van A").build())
                .build();

        admin = Account.builder()
                .id(1L)
                .email("admin@test.com")
                .userProfile(UserProfile.builder().fullName("Admin Manager").build())
                .build();

        course = Course.builder()
                .id(10L)
                .courseName("TOEIC Intensive 650+")
                .totalSessions(24)
                .build();

        fromClass = CourseClass.builder()
                .id(201L)
                .classCode("TOEIC-A01")
                .className("TOEIC 650 Morning A")
                .course(course)
                .currentStudents(20)
                .maxStudents(20)
                .status(ClassStatus.FULL)
                .startDate(LocalDate.now().minusWeeks(2))
                .build();

        toClass = CourseClass.builder()
                .id(202L)
                .classCode("TOEIC-B01")
                .className("TOEIC 650 Evening B")
                .course(course)
                .currentStudents(15)
                .maxStudents(20)
                .status(ClassStatus.OPEN)
                .startDate(LocalDate.now().minusWeeks(1))
                .build();
    }

    @Test
    @DisplayName("Create transfer request: succeeds when student and classes exist")
    void testCreateTransferSuccess() {
        CreateClassTransferRequest request = CreateClassTransferRequest.builder()
                .studentAccountId(100L)
                .fromClassId(201L)
                .toClassId(202L)
                .requestReason("Busy in the morning, want evening class")
                .build();

        when(accountRepository.findById(100L)).thenReturn(Optional.of(student));
        when(classRepository.findById(201L)).thenReturn(Optional.of(fromClass));
        when(classRepository.findById(202L)).thenReturn(Optional.of(toClass));

        StudentClassTransfer savedTransfer = StudentClassTransfer.builder()
                .id(501L)
                .student(student)
                .fromClass(fromClass)
                .toClass(toClass)
                .requestReason(request.getRequestReason())
                .status(TransferStatus.PENDING)
                .build();

        when(transferRepository.save(any(StudentClassTransfer.class))).thenReturn(savedTransfer);

        ClassTransferResponse response = service.createTransfer(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(501L);
        assertThat(response.getStatus()).isEqualTo(TransferStatus.PENDING);
        assertThat(response.getFromClassCode()).isEqualTo("TOEIC-A01");
        assertThat(response.getToClassCode()).isEqualTo("TOEIC-B01");
        verify(transferRepository, times(1)).save(any(StudentClassTransfer.class));
    }

    @Test
    @DisplayName("Approve transfer request: balances student count and updates class statuses")
    void testApproveTransferSuccess() {
        StudentClassTransfer transfer = StudentClassTransfer.builder()
                .id(501L)
                .student(student)
                .fromClass(fromClass)
                .toClass(toClass)
                .status(TransferStatus.PENDING)
                .build();

        CourseEnrollment enrollment = CourseEnrollment.builder()
                .id(88L)
                .accountId(100L)
                .courseClass(fromClass)
                .status(EnrollmentStatus.PAID)
                .build();

        when(transferRepository.findById(501L)).thenReturn(Optional.of(transfer));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(enrollmentRepository.findByCourseClassIdAndStatusAndIsDeletedFalse(eq(201L), eq(EnrollmentStatus.PAID)))
                .thenReturn(List.of(enrollment));
        when(transferRepository.save(any(StudentClassTransfer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApproveTransferRequest request = ApproveTransferRequest.builder()
                .approvalNote("Approved change of shift")
                .build();

        ClassTransferResponse response = service.approveTransfer(501L, request, 1L);

        assertThat(response.getStatus()).isEqualTo(TransferStatus.APPROVED);
        // fromClass was FULL (20), decremented to 19, status changes to OPEN
        assertThat(fromClass.getCurrentStudents()).isEqualTo(19);
        assertThat(fromClass.getStatus()).isEqualTo(ClassStatus.OPEN);
        // toClass was 15, incremented to 16
        assertThat(toClass.getCurrentStudents()).isEqualTo(16);
        verify(classRepository, times(1)).save(fromClass);
        verify(classRepository, times(1)).save(toClass);
        assertThat(enrollment.getCourseClass()).isEqualTo(toClass);
        verify(enrollmentRepository, times(1)).save(enrollment);
    }

    @Test
    @DisplayName("Reject transfer request: updates transfer status and leaves classes intact")
    void testRejectTransferSuccess() {
        StudentClassTransfer transfer = StudentClassTransfer.builder()
                .id(501L)
                .student(student)
                .fromClass(fromClass)
                .toClass(toClass)
                .status(TransferStatus.PENDING)
                .build();

        when(transferRepository.findById(501L)).thenReturn(Optional.of(transfer));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(transferRepository.save(any(StudentClassTransfer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ClassTransferResponse response = service.rejectTransfer(501L, "Target class full", 1L);

        assertThat(response.getStatus()).isEqualTo(TransferStatus.REJECTED);
        assertThat(response.getApprovalNote()).isEqualTo("Target class full");
        verify(classRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create suspension: calculates completed sessions, 6-month expiry, and releases class seat")
    void testCreateSuspensionSuccess() {
        CreateSuspensionRequest request = CreateSuspensionRequest.builder()
                .studentAccountId(100L)
                .classId(201L)
                .reason("Personal health leave for 3 months")
                .months(6)
                .build();

        when(accountRepository.findById(100L)).thenReturn(Optional.of(student));
        when(classRepository.findById(201L)).thenReturn(Optional.of(fromClass));
        when(scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(eq(201L), eq(SessionStatus.COMPLETED)))
                .thenReturn(10L);

        StudentSuspension savedSuspension = StudentSuspension.builder()
                .id(601L)
                .student(student)
                .courseClass(fromClass)
                .completedSessionsCount(10)
                .reason(request.getReason())
                .suspendedAt(LocalDate.now())
                .expiredDate(LocalDate.now().plusMonths(6))
                .status(SuspensionStatus.SUSPENDED)
                .build();

        when(suspensionRepository.save(any(StudentSuspension.class))).thenReturn(savedSuspension);

        StudentSuspensionResponse response = service.createSuspension(request);

        assertThat(response).isNotNull();
        assertThat(response.getCompletedSessionsCount()).isEqualTo(10);
        assertThat(response.getStatus()).isEqualTo(SuspensionStatus.SUSPENDED);
        // Seat released in fromClass: 20 -> 19 and FULL -> OPEN
        assertThat(fromClass.getCurrentStudents()).isEqualTo(19);
        assertThat(fromClass.getStatus()).isEqualTo(ClassStatus.OPEN);
        verify(classRepository, times(1)).save(fromClass);
    }

    @Test
    @DisplayName("Suggested classes for resume: ranks classes by progress delta")
    void testGetSuggestedClassesForResume() {
        StudentSuspension suspension = StudentSuspension.builder()
                .id(601L)
                .student(student)
                .courseClass(fromClass)
                .completedSessionsCount(10) // student paused at session 10
                .status(SuspensionStatus.SUSPENDED)
                .build();

        CourseClass candidate1 = CourseClass.builder()
                .id(301L)
                .classCode("TOEIC-C01")
                .className("TOEIC 650 Class C")
                .course(course)
                .currentStudents(12)
                .maxStudents(20)
                .status(ClassStatus.IN_PROGRESS)
                .build();

        CourseClass candidate2 = CourseClass.builder()
                .id(302L)
                .classCode("TOEIC-C02")
                .className("TOEIC 650 Class D")
                .course(course)
                .currentStudents(14)
                .maxStudents(20)
                .status(ClassStatus.IN_PROGRESS)
                .build();

        when(suspensionRepository.findById(601L)).thenReturn(Optional.of(suspension));
        when(classRepository.findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(eq(10L)))
                .thenReturn(List.of(candidate1, candidate2));

        // candidate1 is at session 8 (delta = |8 - 10| = 2)
        when(scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(eq(301L), eq(SessionStatus.COMPLETED)))
                .thenReturn(8L);
        // candidate2 is at session 11 (delta = |11 - 10| = 1) -> closest match!
        when(scheduledSessionRepository.countByCourseClassIdAndStatusAndIsDeletedFalse(eq(302L), eq(SessionStatus.COMPLETED)))
                .thenReturn(11L);

        List<SuggestedClassForResumeDto> suggestions = service.getSuggestedClassesForResume(601L);

        assertThat(suggestions).hasSize(2);
        // candidate2 should be ranked first because delta = 1 < delta = 2
        assertThat(suggestions.get(0).getClassId()).isEqualTo(302L);
        assertThat(suggestions.get(0).getMatchDelta()).isEqualTo(1);
        assertThat(suggestions.get(1).getClassId()).isEqualTo(301L);
        assertThat(suggestions.get(1).getMatchDelta()).isEqualTo(2);
    }

    @Test
    @DisplayName("Resume study: joins target class, increments students, marks resumed")
    void testResumeStudySuccess() {
        StudentSuspension suspension = StudentSuspension.builder()
                .id(601L)
                .student(student)
                .courseClass(fromClass)
                .completedSessionsCount(10)
                .expiredDate(LocalDate.now().plusMonths(3))
                .status(SuspensionStatus.SUSPENDED)
                .build();

        ResumeStudyRequest request = ResumeStudyRequest.builder()
                .resumedClassId(202L)
                .note("Resume into evening class")
                .build();

        when(suspensionRepository.findById(601L)).thenReturn(Optional.of(suspension));
        when(classRepository.findById(202L)).thenReturn(Optional.of(toClass));
        when(suspensionRepository.save(any(StudentSuspension.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StudentSuspensionResponse response = service.resumeStudy(601L, request);

        assertThat(response.getStatus()).isEqualTo(SuspensionStatus.RESUMED);
        // toClass students incremented from 15 to 16
        assertThat(toClass.getCurrentStudents()).isEqualTo(16);
        verify(classRepository, times(1)).save(toClass);
    }

    @Test
    @DisplayName("Resume study: fails when target class is already FULL")
    void testResumeStudyThrowsWhenClassFull() {
        StudentSuspension suspension = StudentSuspension.builder()
                .id(601L)
                .student(student)
                .courseClass(fromClass)
                .completedSessionsCount(10)
                .expiredDate(LocalDate.now().plusMonths(3))
                .status(SuspensionStatus.SUSPENDED)
                .build();

        toClass.setCurrentStudents(20);
        toClass.setStatus(ClassStatus.FULL);

        ResumeStudyRequest request = ResumeStudyRequest.builder()
                .resumedClassId(202L)
                .build();

        when(suspensionRepository.findById(601L)).thenReturn(Optional.of(suspension));
        when(classRepository.findById(202L)).thenReturn(Optional.of(toClass));

        assertThatThrownBy(() -> service.resumeStudy(601L, request))
                .isInstanceOf(AppException.class);

        verify(classRepository, never()).save(any());
    }
}
