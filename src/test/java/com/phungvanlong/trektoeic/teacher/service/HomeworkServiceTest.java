package com.phungvanlong.trektoeic.teacher.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkAssignmentResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkSubmissionResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CurriculumLessonRepository;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.teacher.dto.request.CreateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.GradeSubmissionRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.SubmitHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.entity.HomeworkAssignment;
import com.phungvanlong.trektoeic.teacher.entity.StudentHomeworkSubmission;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentStatus;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentType;
import com.phungvanlong.trektoeic.teacher.enums.SubmissionStatus;
import com.phungvanlong.trektoeic.teacher.mapper.TeacherMapper;
import com.phungvanlong.trektoeic.teacher.repository.HomeworkAssignmentRepository;
import com.phungvanlong.trektoeic.teacher.repository.StudentHomeworkSubmissionRepository;
import com.phungvanlong.trektoeic.teacher.service.impl.HomeworkServiceImpl;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomeworkServiceTest {

    @Mock
    private HomeworkAssignmentRepository homeworkAssignmentRepository;

    @Mock
    private StudentHomeworkSubmissionRepository studentHomeworkSubmissionRepository;

    @Mock
    private CourseClassRepository courseClassRepository;

    @Mock
    private CourseEnrollmentRepository courseEnrollmentRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CurriculumLessonRepository curriculumLessonRepository;

    @Spy
    private TeacherMapper teacherMapper = org.mapstruct.factory.Mappers.getMapper(TeacherMapper.class);

    @InjectMocks
    private HomeworkServiceImpl homeworkService;

    private CourseClass courseClass;
    private Account teacher;
    private Account student;
    private HomeworkAssignment assignment;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @BeforeEach
    void setUp() {
        courseClass = CourseClass.builder().id(100L).classCode("TOEIC-K1").teacherId(2L).build();
        teacher = Account.builder().id(2L).email("teacher@trektoeic.com").build();
        student = Account.builder().id(50L).email("student@trektoeic.com").build();
        authenticateAs(RoleType.TEACHER, 2L, "teacher@trektoeic.com");

        assignment = HomeworkAssignment.builder()
                .id(10L)
                .courseClass(courseClass)
                .teacher(teacher)
                .title("Bài tập Buổi 01")
                .assignmentType(AssignmentType.TOEIC_PRACTICE)
                .dueDate(LocalDateTime.now().plusDays(2))
                .allowLateSubmission(true)
                .maxScore(100)
                .status(AssignmentStatus.PUBLISHED)
                .build();
    }

    @Test
    void createHomework_Success() {
        CreateHomeworkRequest req = CreateHomeworkRequest.builder()
                .classId(100L)
                .title("Bài tập Buổi 02")
                .assignmentType(AssignmentType.VOCAB_DICTATION)
                .dueDate(LocalDateTime.now().plusDays(3))
                .maxScore(100)
                .build();

        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(teacher));
        when(homeworkAssignmentRepository.save(any(HomeworkAssignment.class)))
                .thenAnswer(inv -> {
                    HomeworkAssignment a = inv.getArgument(0);
                    a.setId(11L);
                    return a;
                });

        HomeworkAssignmentResponse res = homeworkService.createHomework(2L, req);

        assertNotNull(res);
        assertEquals(11L, res.getId());
        assertEquals("Bài tập Buổi 02", res.getTitle());
        assertEquals(AssignmentType.VOCAB_DICTATION, res.getAssignmentType());
    }

    @Test
    void getHomeworkByClass_Success() {
        when(courseClassRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(courseClass));
        when(homeworkAssignmentRepository.findByCourseClassIdAndIsDeletedFalseOrderByDueDateDesc(100L))
                .thenReturn(List.of(assignment));

        List<HomeworkAssignmentResponse> list = homeworkService.getHomeworkByClass(100L);

        assertNotNull(list);
        assertEquals(1, list.size());
        assertEquals("Bài tập Buổi 01", list.get(0).getTitle());
    }

    @Test
    void submitHomework_OnTime_Success() {
        authenticateAs(RoleType.STUDENT, 50L, "student@trektoeic.com");
        SubmitHomeworkRequest req = SubmitHomeworkRequest.builder()
                .submissionData("{\"answers\": [\"A\", \"B\", \"C\"]}")
                .score(90.0)
                .build();

        when(homeworkAssignmentRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(assignment));
        when(accountRepository.findById(50L)).thenReturn(Optional.of(student));
        when(courseEnrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(100L, 50L))
                .thenReturn(Optional.of(CourseEnrollment.builder().id(500L).accountId(50L).courseClass(courseClass).build()));
        when(studentHomeworkSubmissionRepository.findByAssignmentIdAndStudentIdAndIsDeletedFalse(10L, 50L))
                .thenReturn(Optional.empty());
        when(studentHomeworkSubmissionRepository.save(any(StudentHomeworkSubmission.class)))
                .thenAnswer(inv -> {
                    StudentHomeworkSubmission s = inv.getArgument(0);
                    s.setId(101L);
                    return s;
                });

        HomeworkSubmissionResponse res = homeworkService.submitHomework(50L, 10L, req);

        assertNotNull(res);
        assertEquals(90.0, res.getScore());
        assertEquals(false, res.getIsLate());
        assertEquals(SubmissionStatus.GRADED, res.getStatus());
    }

    @Test
    void submitHomework_Late_DeductsTenPercent() {
        authenticateAs(RoleType.STUDENT, 50L, "student@trektoeic.com");
        assignment.setDueDate(LocalDateTime.now().minusHours(2)); // Past due

        SubmitHomeworkRequest req = SubmitHomeworkRequest.builder()
                .submissionData("{\"answers\": [\"A\", \"B\", \"C\"]}")
                .score(100.0)
                .build();

        when(homeworkAssignmentRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(assignment));
        when(accountRepository.findById(50L)).thenReturn(Optional.of(student));
        when(courseEnrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(100L, 50L))
                .thenReturn(Optional.of(CourseEnrollment.builder().id(500L).accountId(50L).courseClass(courseClass).build()));
        when(studentHomeworkSubmissionRepository.findByAssignmentIdAndStudentIdAndIsDeletedFalse(10L, 50L))
                .thenReturn(Optional.empty());
        when(studentHomeworkSubmissionRepository.save(any(StudentHomeworkSubmission.class)))
                .thenAnswer(inv -> {
                    StudentHomeworkSubmission s = inv.getArgument(0);
                    s.setId(102L);
                    return s;
                });

        HomeworkSubmissionResponse res = homeworkService.submitHomework(50L, 10L, req);

        assertNotNull(res);
        assertEquals(true, res.getIsLate());
        assertEquals(90.0, res.getScore()); // 100 * 0.9 = 90
    }

    @Test
    void submitHomework_PastDue_NotAllowed_ThrowsException() {
        authenticateAs(RoleType.STUDENT, 50L, "student@trektoeic.com");
        assignment.setDueDate(LocalDateTime.now().minusHours(2));
        assignment.setAllowLateSubmission(false); // Disallow late submission

        SubmitHomeworkRequest req = SubmitHomeworkRequest.builder()
                .submissionData("{\"answers\": []}")
                .build();

        when(homeworkAssignmentRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(assignment));
        when(accountRepository.findById(50L)).thenReturn(Optional.of(student));
        when(courseEnrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(100L, 50L))
                .thenReturn(Optional.of(CourseEnrollment.builder().id(500L).accountId(50L).courseClass(courseClass).build()));

        AppException ex = assertThrows(AppException.class, () -> homeworkService.submitHomework(50L, 10L, req));
        assertEquals(ErrorCode.SUBMISSION_PAST_DUE, ex.getErrorCode());
    }

    @Test
    void gradeSubmission_Success() {
        StudentHomeworkSubmission sub = StudentHomeworkSubmission.builder()
                .id(103L)
                .assignment(assignment)
                .student(student)
                .submissionTime(LocalDateTime.now())
                .status(SubmissionStatus.SUBMITTED)
                .build();

        GradeSubmissionRequest req = GradeSubmissionRequest.builder()
                .score(85.0)
                .teacherFeedback("Làm bài rất tốt, chú ý từ vựng Part 3.")
                .build();

        when(studentHomeworkSubmissionRepository.findByIdAndIsDeletedFalse(103L)).thenReturn(Optional.of(sub));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(teacher));
        when(studentHomeworkSubmissionRepository.save(any(StudentHomeworkSubmission.class))).thenReturn(sub);

        HomeworkSubmissionResponse res = homeworkService.gradeSubmission(2L, 103L, req);

        assertNotNull(res);
        assertEquals(85.0, sub.getScore());
        assertEquals("Làm bài rất tốt, chú ý từ vựng Part 3.", sub.getTeacherFeedback());
        assertEquals(SubmissionStatus.GRADED, sub.getStatus());
    }

    private void authenticateAs(RoleType role, Long accountId, String email) {
        UserPrincipal principal = UserPrincipal.create(accountId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}

