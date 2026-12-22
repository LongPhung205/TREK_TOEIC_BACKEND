package com.phungvanlong.trektoeic.teacher.service;

import com.phungvanlong.trektoeic.teacher.dto.response.StudentAnalyticsResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.StudentEvaluationResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.exam.repository.ExamAnswerRepository;
import com.phungvanlong.trektoeic.exam.repository.ExamAttemptRepository;
import com.phungvanlong.trektoeic.teacher.dto.request.CreateEvaluationRequest;
import com.phungvanlong.trektoeic.teacher.entity.StudentEvaluation;
import com.phungvanlong.trektoeic.teacher.enums.EvaluationPeriod;
import com.phungvanlong.trektoeic.teacher.repository.StudentEvaluationRepository;
import com.phungvanlong.trektoeic.teacher.repository.StudentHomeworkSubmissionRepository;
import com.phungvanlong.trektoeic.teacher.service.impl.StudentAnalyticsServiceImpl;
import com.phungvanlong.trektoeic.teacher.mapper.TeacherMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentAnalyticsServiceTest {

    @Mock
    private CourseEnrollmentRepository courseEnrollmentRepository;

    @Mock
    private CourseClassRepository courseClassRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private StudentEvaluationRepository studentEvaluationRepository;

    @Mock
    private StudentHomeworkSubmissionRepository studentHomeworkSubmissionRepository;

    @Mock
    private ExamAnswerRepository examAnswerRepository;

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Spy
    private TeacherMapper teacherMapper = org.mapstruct.factory.Mappers.getMapper(TeacherMapper.class);

    @InjectMocks
    private StudentAnalyticsServiceImpl studentAnalyticsService;

    private CourseClass courseClass;
    private Account teacher;
    private Account student;
    private CourseEnrollment enrollment;

    @BeforeEach
    void setUp() {
        courseClass = CourseClass.builder().id(100L).className("Lớp TOEIC 650+").build();
        teacher = Account.builder().id(2L).email("teacher@trektoeic.com").build();
        student = Account.builder().id(50L).email("student@trektoeic.com").build();

        enrollment = CourseEnrollment.builder()
                .id(500L)
                .accountId(50L)
                .courseClass(courseClass)
                .studentName("Nguyen Van B")
                .studentEmail("student@trektoeic.com")
                .entryTestScore(500)
                .targetScore(650)
                .attendanceRate(90.0)
                .homeworkCompletionRate(80.0)
                .build();
    }

    @Test
    void getStudentAnalytics_Success() {
        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(courseEnrollmentRepository.findFirstByCourseClassIdAndAccountIdAndIsDeletedFalseOrderByCreatedAtDesc(100L, 50L))
                .thenReturn(Optional.of(enrollment));
        when(studentHomeworkSubmissionRepository.findByStudentIdAndIsDeletedFalseOrderBySubmissionTimeDesc(50L))
                .thenReturn(List.of());
        when(examAnswerRepository.findByStudentIdAndAttemptStatusAndMode(any(), any(), any()))
                .thenReturn(List.of());
        when(examAttemptRepository.findByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderBySubmittedAtAsc(any(), any(), any()))
                .thenReturn(List.of());
        when(studentEvaluationRepository.findByCourseClassIdAndStudentIdAndIsDeletedFalseOrderByEvaluatedAtDesc(100L, 50L))
                .thenReturn(List.of());

        StudentAnalyticsResponse response = studentAnalyticsService.getStudentAnalytics(100L, 50L);

        assertNotNull(response);
        assertEquals("Nguyen Van B", response.getStudentName());
        assertEquals(500, response.getEntryTestScore());
        assertEquals(650, response.getTargetScore());
        assertEquals(7, response.getPartAccuracies().size()); // 7 parts
        assertEquals(3, response.getTopWeaknesses().size());
        assertEquals(0, response.getScoreHistory().size());
    }

    @Test
    void createEvaluation_Success() {
        CreateEvaluationRequest req = CreateEvaluationRequest.builder()
                .classId(100L)
                .studentId(50L)
                .evaluationPeriod(EvaluationPeriod.MID_TERM)
                .listeningAssessment("Khả năng bắt âm tốt, cần chú ý bẫy nối âm Part 3.")
                .readingAssessment("Ngữ pháp chắc, đọc quét Part 7 hơi chậm.")
                .attitudeAssessment("Nhiệt tình tham gia thảo luận trên lớp.")
                .recommendedAction("Luyện 30 câu Part 7 mỗi ngày.")
                .build();

        StudentEvaluation eval = StudentEvaluation.builder()
                .id(200L)
                .courseClass(courseClass)
                .student(student)
                .teacher(teacher)
                .evaluationPeriod(EvaluationPeriod.MID_TERM)
                .listeningAssessment(req.getListeningAssessment())
                .readingAssessment(req.getReadingAssessment())
                .attitudeAssessment(req.getAttitudeAssessment())
                .recommendedAction(req.getRecommendedAction())
                .evaluatedAt(LocalDateTime.now())
                .build();

        when(courseClassRepository.findById(100L)).thenReturn(Optional.of(courseClass));
        when(accountRepository.findById(50L)).thenReturn(Optional.of(student));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(teacher));
        when(studentEvaluationRepository.save(any(StudentEvaluation.class))).thenReturn(eval);

        StudentEvaluationResponse res = studentAnalyticsService.createEvaluation(2L, req);

        assertNotNull(res);
        assertEquals(200L, res.getId());
        assertEquals(EvaluationPeriod.MID_TERM, res.getEvaluationPeriod());
        assertEquals("Luyện 30 câu Part 7 mỗi ngày.", res.getRecommendedAction());
    }
}

