package com.phungvanlong.trektoeic.exam;

import com.phungvanlong.trektoeic.exam.dto.response.AttemptResultResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.exam.dto.response.StudentExamTestItemResponse;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.exam.dto.request.SaveProgressRequest;
import com.phungvanlong.trektoeic.exam.dto.request.StudentAnswerDto;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import com.phungvanlong.trektoeic.exam.mapper.ExamMapper;
import com.phungvanlong.trektoeic.exam.repository.ExamAnswerRepository;
import com.phungvanlong.trektoeic.exam.repository.ExamAttemptRepository;
import com.phungvanlong.trektoeic.exam.service.ExamRedisService;
import com.phungvanlong.trektoeic.exam.service.ToeicScoreCalculator;
import com.phungvanlong.trektoeic.exam.service.impl.StudentExamServiceImpl;
import com.phungvanlong.trektoeic.learning.event.ExamAttemptCompletedEvent;
import com.phungvanlong.trektoeic.learning.repository.RemediationPlanDayRepository;
import com.phungvanlong.trektoeic.live.repository.LiveExamSessionRepository;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentExamServiceTest {

    @Mock
    private ToeicTestRepository testRepository;

    @Mock
    private TestQuestionRepository testQuestionRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ExamAttemptRepository attemptRepository;

    @Mock
    private ExamAnswerRepository answerRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ToeicScoreCalculator scoreCalculator;

    @Mock
    private ExamRedisService examRedisService;

    @Mock
    private RemediationPlanDayRepository remediationPlanDayRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private LiveExamSessionRepository liveExamSessionRepository;

    @Spy
    private ExamMapper examMapper = org.mapstruct.factory.Mappers.getMapper(ExamMapper.class);

    @InjectMocks
    private StudentExamServiceImpl studentExamService;

    private Account mockStudent;

    @BeforeEach
    void setUp() {
        mockStudent = Account.builder()
                .id(100L)
                .email("student@trektoeic.com")
                .build();

        UserPrincipal principal = UserPrincipal.create(100L, "student@trektoeic.com", RoleType.STUDENT);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("getAvailableTests: Batch mapping populates completed counts and student attempt status correctly")
    void testGetAvailableTests_BatchMapping_Success() {
        ToeicTest test1 = ToeicTest.builder()
                .id(1L)
                .testCode("ETS2024-T1")
                .title("ETS 2024 Test 1")
                .testType(TestType.FULL_TEST)
                .durationMinutes((short) 120)
                .totalQuestions((short) 200)
                .status(TestStatus.PUBLISHED)
                .build();

        ToeicTest test2 = ToeicTest.builder()
                .id(2L)
                .testCode("ETS2024-T2")
                .title("ETS 2024 Test 2")
                .testType(TestType.FULL_TEST)
                .durationMinutes((short) 120)
                .totalQuestions((short) 200)
                .status(TestStatus.PUBLISHED)
                .build();

        Pageable pageable = PageRequest.of(0, 10);
        Page<ToeicTest> testPage = new PageImpl<>(List.of(test1, test2), pageable, 2);

        when(testRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(testPage);

        List<Object[]> countRows = new ArrayList<>();
        countRows.add(new Object[]{1L, 45L});
        countRows.add(new Object[]{2L, 10L});
        when(attemptRepository.countCompletedAttemptsByTestIdsIn(List.of(1L, 2L))).thenReturn(countRows);

        when(attemptRepository.findCompletedTestIdsByAccountIdAndTestIdsIn(100L, List.of(1L, 2L)))
                .thenReturn(Set.of(1L));

        ExamAttempt inProgressAttempt = ExamAttempt.builder()
                .id(999L)
                .test(test2)
                .status(AttemptStatus.IN_PROGRESS)
                .build();
        when(attemptRepository.findInProgressAttemptsByAccountIdAndTestIdsIn(100L, List.of(1L, 2L)))
                .thenReturn(List.of(inProgressAttempt));

        Page<StudentExamTestItemResponse> result = studentExamService.getAvailableTests("ETS_2024", "ALL", null, pageable);

        assertNotNull(result);
        assertEquals(2, result.getContent().size());

        StudentExamTestItemResponse item1 = result.getContent().get(0);
        assertEquals("ETS2024-T1", item1.getTestCode());
        assertEquals(45L, item1.getTotalCompletedAttempts());
        assertTrue(item1.getHasCompletedByMe());
        assertFalse(item1.getHasInProgressByMe());

        StudentExamTestItemResponse item2 = result.getContent().get(1);
        assertEquals("ETS2024-T2", item2.getTestCode());
        assertEquals(10L, item2.getTotalCompletedAttempts());
        assertFalse(item2.getHasCompletedByMe());
        assertTrue(item2.getHasInProgressByMe());
        assertEquals(999L, item2.getInProgressAttemptId());
    }

    @Test
    @DisplayName("getTestOverview: Returns test details with student status")
    void testGetTestOverview_Success() {
        ToeicTest test = ToeicTest.builder()
                .id(1L)
                .testCode("ETS2024-T1")
                .title("ETS 2024 Test 1")
                .testType(TestType.FULL_TEST)
                .durationMinutes((short) 120)
                .totalQuestions((short) 200)
                .status(TestStatus.PUBLISHED)
                .build();

        when(testRepository.findById(1L)).thenReturn(Optional.of(test));
        when(attemptRepository.hasCompletedAttempt(100L, 1L)).thenReturn(true);
        when(attemptRepository.findFirstByAccountIdAndTestIdAndStatusAndMode(
                100L, 1L, AttemptStatus.IN_PROGRESS, AttemptMode.FULL_TEST))
                .thenReturn(Optional.empty());
        when(attemptRepository.countCompletedAttemptsByTestId(1L)).thenReturn(55L);

        StudentExamTestItemResponse response = studentExamService.getTestOverview(1L);

        assertNotNull(response);
        assertEquals("ETS2024-T1", response.getTestCode());
        assertTrue(response.getHasCompletedByMe());
        assertEquals(55L, response.getTotalCompletedAttempts());
    }

    @Test
    @DisplayName("startExamAttempt: Creates a new attempt session")
    void testStartExamAttempt_Success() {
        ToeicTest test = ToeicTest.builder()
                .id(1L)
                .testCode("ETS2024-T1")
                .title("ETS 2024 Test 1")
                .testType(TestType.FULL_TEST)
                .durationMinutes((short) 120)
                .totalQuestions((short) 200)
                .status(TestStatus.PUBLISHED)
                .build();

        when(accountRepository.findById(100L)).thenReturn(Optional.of(mockStudent));
        when(testRepository.findById(1L)).thenReturn(Optional.of(test));
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(Collections.emptyList());

        ExamAttempt savedAttempt = ExamAttempt.builder()
                .id(50L)
                .account(mockStudent)
                .test(test)
                .status(AttemptStatus.IN_PROGRESS)
                .mode(AttemptMode.FULL_TEST)
                .startedAt(LocalDateTime.now())
                .build();

        when(attemptRepository.save(any(ExamAttempt.class))).thenReturn(savedAttempt);

        AttemptStartResponse response = studentExamService.startExamAttempt(1L, null);

        assertNotNull(response);
        assertEquals(50L, response.getAttemptId());
        assertEquals("ETS2024-T1", response.getTestCode());
        assertEquals(7200, response.getRemainingSeconds());
    }

    @Test
    @DisplayName("resumeAttempt: Throws ATTEMPT_ACCESS_DENIED when attempting to resume someone else's attempt")
    void testResumeAttempt_AccessDenied_WhenNotOwner() {
        Account anotherAccount = Account.builder().id(999L).build();
        ExamAttempt attempt = ExamAttempt.builder()
                .id(50L)
                .account(anotherAccount)
                .build();

        when(attemptRepository.findById(50L)).thenReturn(Optional.of(attempt));

        AppException ex = assertThrows(AppException.class, () -> studentExamService.resumeAttempt(50L));
        assertEquals(ErrorCode.ATTEMPT_ACCESS_DENIED, ex.getErrorCode());
    }

    @Test
    @DisplayName("saveProgress: Saves answers to Redis cache")
    void testSaveProgress_Success() {
        ExamAttempt attempt = ExamAttempt.builder()
                .id(50L)
                .account(mockStudent)
                .status(AttemptStatus.IN_PROGRESS)
                .build();

        when(attemptRepository.findById(50L)).thenReturn(Optional.of(attempt));

        SaveProgressRequest request = SaveProgressRequest.builder()
                .answers(List.of(
                        StudentAnswerDto.builder().questionId(10L).option("A").build(),
                        StudentAnswerDto.builder().questionId(11L).option("C").build()
                ))
                .build();

        studentExamService.saveProgress(50L, request);

        verify(examRedisService).saveProgress(eq(50L), eq(request.getAnswers()));
    }

    @Test
    @DisplayName("submitAttempt: Finalizes attempt and invokes score calculator")
    void testSubmitAttempt_Success() {
        ToeicTest test = ToeicTest.builder()
                .id(1L)
                .testCode("ETS2024-T1")
                .totalQuestions((short) 200)
                .durationMinutes((short) 120)
                .status(TestStatus.PUBLISHED)
                .build();

        ExamAttempt attempt = ExamAttempt.builder()
                .id(50L)
                .account(mockStudent)
                .test(test)
                .status(AttemptStatus.IN_PROGRESS)
                .mode(AttemptMode.FULL_TEST)
                .startedAt(LocalDateTime.now().minusMinutes(60))
                .build();

        when(attemptRepository.findById(50L)).thenReturn(Optional.of(attempt));
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(Collections.emptyList());
        when(examRedisService.getProgress(50L)).thenReturn(Collections.emptyList());
        when(attemptRepository.save(any(ExamAttempt.class))).thenReturn(attempt);

        ToeicScoreCalculator.ScoreResult mockScoreResult = ToeicScoreCalculator.ScoreResult.builder()
                .listeningScore(5)
                .readingScore(5)
                .totalScore(10)
                .build();
        when(scoreCalculator.calculate(anyInt(), anyInt())).thenReturn(mockScoreResult);
        when(answerRepository.findByAttemptId(50L)).thenReturn(Collections.emptyList());

        AttemptResultResponse result = studentExamService.submitAttempt(50L, null);

        assertNotNull(result);
        assertEquals(50L, result.getAttemptId());
        assertEquals(AttemptStatus.COMPLETED, result.getStatus());
        verify(examRedisService).deleteProgress(50L);
        verify(eventPublisher).publishEvent(any(ExamAttemptCompletedEvent.class));
    }
}
