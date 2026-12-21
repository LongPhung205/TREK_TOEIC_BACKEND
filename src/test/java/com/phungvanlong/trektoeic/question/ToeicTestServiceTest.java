package com.phungvanlong.trektoeic.question;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.AddTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionOrderItem;
import com.phungvanlong.trektoeic.question.dto.request.RandomTestGenerateRequest;
import com.phungvanlong.trektoeic.question.dto.request.RejectTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.ReorderTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.ToeicTestFilterRequest;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.impl.ToeicTestServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ToeicTestServiceTest {

    @Mock
    private ToeicTestRepository testRepository;

    @Mock
    private TestQuestionRepository testQuestionRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private QuestionPassageRepository passageRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private QuestionMapper questionMapper = org.mapstruct.factory.Mappers.getMapper(QuestionMapper.class);

    @InjectMocks
    private ToeicTestServiceImpl testService;

    private ToeicTest testEntity;
    private Question sampleQuestion;
    private TestQuestion testQuestionItem;

    @BeforeEach
    void setUp() {
        testEntity = ToeicTest.builder()
                .id(1L)
                .testCode("ETS2018-T1")
                .title("ETS 2018 Test 1")
                .titleVi("Đề thi thử TOEIC ETS 2018 Test 1")
                .testType(TestType.FULL_TEST)
                .totalQuestions((short) 200)
                .durationMinutes((short) 120)
                .status(TestStatus.DRAFT)
                .series("ETS 2018")
                .testNumber((short) 1)
                .build();

        sampleQuestion = Question.builder()
                .id(101L)
                .questionCode("ETS2018-T1-Q1")
                .partNumber((short) 1)
                .questionText("Sample Question")
                .optionA("A")
                .optionB("B")
                .optionC("C")
                .optionD("D")
                .correctOption("A")
                .difficulty(DifficultyLevel.EASY)
                .explanation("Explanation text for testing")
                .build();

        testQuestionItem = TestQuestion.builder()
                .id(50L)
                .test(testEntity)
                .question(sampleQuestion)
                .displayOrder((short) 1)
                .section("LISTENING")
                .build();
    }

    @Test
    @DisplayName("Should create TOEIC test frame successfully")
    void testCreateTest_Success() {
        CreateToeicTestRequest req = CreateToeicTestRequest.builder()
                .testCode("ETS2018-T1")
                .title("ETS 2018 Test 1")
                .testType(TestType.FULL_TEST)
                .totalQuestions((short) 200)
                .durationMinutes((short) 120)
                .build();

        when(testRepository.save(any(ToeicTest.class))).thenReturn(testEntity);

        ToeicTestResponse response = testService.createTest(req, null);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getTestCode()).isEqualTo("ETS2018-T1");
        assertThat(response.getStatus()).isEqualTo(TestStatus.DRAFT);
        verify(testRepository).save(any(ToeicTest.class));
    }

    @Test
    @DisplayName("Should retrieve test detail with questions")
    void testGetTestDetail_Success() {
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(List.of(testQuestionItem));

        ToeicTestDetailResponse response = testService.getTestDetail(1L);

        assertThat(response).isNotNull();
        assertThat(response.getTest().getId()).isEqualTo(1L);
        assertThat(response.getQuestions()).hasSize(1);
        assertThat(response.getQuestions().get(0).getDisplayOrder()).isEqualTo((short) 1);
        assertThat(response.getQuestions().get(0).getQuestion().getId()).isEqualTo(101L);
    }

    @Test
    @DisplayName("Should generate random test questions while preserving passage clusters")
    void testGenerateRandomTest_PreservesPassages() {
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        Question qPart1 = Question.builder().id(1L).partNumber((short) 1).questionCode("P1-Q1").build();
        when(questionRepository.findByPartNumberAndIsDeletedFalse((short) 1)).thenReturn(List.of(qPart1));

        QuestionPassage p3 = QuestionPassage.builder().id(30L).partNumber((short) 3).passageCode("PAS-P3").build();
        Question q3a = Question.builder().id(31L).partNumber((short) 3).passage(p3).questionNumberInPart((short) 1)
                .build();
        Question q3b = Question.builder().id(32L).partNumber((short) 3).passage(p3).questionNumberInPart((short) 2)
                .build();
        Question q3c = Question.builder().id(33L).partNumber((short) 3).passage(p3).questionNumberInPart((short) 3)
                .build();

        when(passageRepository.findByPartNumberAndIsDeletedFalse((short) 3)).thenReturn(List.of(p3));
        when(questionRepository.findByPassageIdAndIsDeletedFalseOrderByQuestionNumberInPartAsc(30L))
                .thenReturn(List.of(q3a, q3b, q3c));

        RandomTestGenerateRequest req = RandomTestGenerateRequest.builder()
                .partDistribution(Map.of(1, 1, 3, 3))
                .build();

        ToeicTestDetailResponse response = testService.generateRandomTest(1L, req);

        assertThat(response).isNotNull();
        verify(testQuestionRepository).deleteByTestId(1L);
        verify(testQuestionRepository).saveAll(any());
        assertThat(testEntity.getTotalQuestions()).isEqualTo((short) 4);
    }

    @Test
    @DisplayName("Should throw exception when attempting to generate random questions on non-draft test")
    void testGenerateRandomTest_NotModifiable() {
        testEntity.setStatus(TestStatus.PUBLISHED);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        assertThatThrownBy(() -> testService.generateRandomTest(1L, null))
                .isInstanceOf(AppException.class)
                .hasMessageContaining(ErrorCode.TEST_NOT_MODIFIABLE.getMessage());
    }

    @Test
    @DisplayName("Should add questions to test and update display order")
    void testAddQuestionsToTest_Success() {
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testQuestionRepository.findFirstByTestIdOrderByDisplayOrderDesc(1L))
                .thenReturn(Optional.of(testQuestionItem));
        when(testQuestionRepository.existsByTestIdAndQuestionId(1L, 102L)).thenReturn(false);

        Question q2 = Question.builder().id(102L).partNumber((short) 5).build();
        when(questionRepository.findByIdAndIsDeletedFalse(102L)).thenReturn(Optional.of(q2));
        when(testQuestionRepository.countByTestId(1L)).thenReturn(2L);

        AddTestQuestionsRequest req = AddTestQuestionsRequest.builder()
                .questionIds(List.of(102L))
                .build();

        ToeicTestDetailResponse res = testService.addQuestionsToTest(1L, req);

        assertThat(res).isNotNull();
        verify(testQuestionRepository).saveAll(any());
    }

    @Test
    @DisplayName("Should remove question from test and re-sequence display orders")
    void testRemoveQuestionFromTest_Success() {
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        testService.removeQuestionFromTest(1L, 101L);

        verify(testQuestionRepository).deleteByTestIdAndQuestionId(1L, 101L);
    }

    @Test
    @DisplayName("Should reorder test questions")
    void testReorderTestQuestions_Success() {
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testQuestionRepository.findByTestIdAndQuestionId(1L, 101L)).thenReturn(Optional.of(testQuestionItem));

        ReorderTestQuestionsRequest req = ReorderTestQuestionsRequest.builder()
                .orders(List.of(QuestionOrderItem.builder().questionId(101L).displayOrder((short) 5).build()))
                .build();

        ToeicTestDetailResponse res = testService.reorderTestQuestions(1L, req);

        assertThat(res).isNotNull();
        assertThat(testQuestionItem.getDisplayOrder()).isEqualTo((short) 5);
        verify(testQuestionRepository).save(testQuestionItem);
    }

    @Test
    @DisplayName("Should filter tests with Specification")
    void testFilterTests_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        when(testRepository.findAll(ArgumentMatchers.<Specification<ToeicTest>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(testEntity), pageable, 1));

        ToeicTestFilterRequest filter = ToeicTestFilterRequest.builder()
                .status(TestStatus.DRAFT)
                .series("ETS 2018")
                .build();

        Page<ToeicTestResponse> page = testService.filterTests(filter, pageable);

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getTestCode()).isEqualTo("ETS2018-T1");
    }

    @Test
    @DisplayName("Should soft delete test")
    void testDeleteTest_Success() {
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        testService.deleteTest(1L);

        assertThat(testEntity.isDeleted()).isTrue();
        verify(testRepository).save(testEntity);
    }

    @Test
    @DisplayName("Should submit test for review successfully when all questions valid")
    void testSubmitReview_Success() {
        testEntity.setTestType(TestType.MINI_TEST);
        testEntity.setStatus(TestStatus.DRAFT);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testRepository.save(any(ToeicTest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Create 20 valid questions for MINI_TEST
        List<TestQuestion> items = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            Question q = Question.builder()
                    .id((long) i)
                    .questionCode("MINI-Q" + i)
                    .partNumber((short) 5)
                    .questionText("Question text " + i)
                    .optionA("A").optionB("B").optionC("C").optionD("D")
                    .correctOption("A")
                    .explanation("Lời giải thích chi tiết câu hỏi trên 20 ký tự.")
                    .build();
            TestQuestion tq = TestQuestion.builder()
                    .id((long) i)
                    .test(testEntity)
                    .question(q)
                    .displayOrder((short) i)
                    .build();
            items.add(tq);
        }
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(items);

        ToeicTestResponse res = testService.submitReview(1L);

        assertThat(res).isNotNull();
        assertThat(testEntity.getStatus()).isEqualTo(TestStatus.PENDING_REVIEW);
        assertThat(testEntity.getRejectionReason()).isNull();
        verify(testRepository).save(testEntity);
    }

    @Test
    @DisplayName("Should throw exception when submit test with invalid status")
    void testSubmitReview_InvalidStatus_ThrowsException() {
        testEntity.setStatus(TestStatus.PUBLISHED);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        assertThatThrownBy(() -> testService.submitReview(1L))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEST_INVALID_STATUS_TRANSITION);
    }

    @Test
    @DisplayName("Should throw exception when Full Test question count is not 200")
    void testSubmitReview_FullTest_QuestionCountMismatch_ThrowsException() {
        testEntity.setTestType(TestType.FULL_TEST);
        testEntity.setStatus(TestStatus.DRAFT);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        List<TestQuestion> items = List.of(testQuestionItem); // Only 1 question instead of 200
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(items);

        assertThatThrownBy(() -> testService.submitReview(1L))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEST_QUESTION_COUNT_INVALID);
    }

    @Test
    @DisplayName("Should throw exception when question in test is missing explanation")
    void testSubmitReview_MissingExplanation_ThrowsException() {
        testEntity.setTestType(TestType.MINI_TEST);
        testEntity.setStatus(TestStatus.DRAFT);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        List<TestQuestion> items = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            Question q = Question.builder()
                    .id((long) i)
                    .questionCode("MINI-Q" + i)
                    .partNumber((short) 5)
                    .questionText("Question text " + i)
                    .explanation(i == 1 ? "Short" : "Lời giải thích chi tiết câu hỏi trên 20 ký tự.")
                    .build();
            TestQuestion tq = TestQuestion.builder()
                    .id((long) i)
                    .test(testEntity)
                    .question(q)
                    .displayOrder((short) i)
                    .build();
            items.add(tq);
        }
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(items);

        assertThatThrownBy(() -> testService.submitReview(1L))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEST_INCOMPLETE_QUESTIONS);
    }

    @Test
    @DisplayName("Should throw exception when listening question in test is missing audio")
    void testSubmitReview_MissingAudio_ThrowsException() {
        testEntity.setTestType(TestType.MINI_TEST);
        testEntity.setStatus(TestStatus.DRAFT);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        List<TestQuestion> items = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            Question q = Question.builder()
                    .id((long) i)
                    .questionCode("MINI-Q" + i)
                    .partNumber((short) 1)
                    .imageUrl("http://localhost/image.png")
                    .audioUrl(null) // missing audio
                    .questionText("Question text " + i)
                    .explanation("Lời giải thích chi tiết câu hỏi trên 20 ký tự.")
                    .build();
            TestQuestion tq = TestQuestion.builder()
                    .id((long) i)
                    .test(testEntity)
                    .question(q)
                    .displayOrder((short) i)
                    .build();
            items.add(tq);
        }
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(items);

        assertThatThrownBy(() -> testService.submitReview(1L))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEST_MISSING_AUDIO);
    }

    @Test
    @DisplayName("Should approve test successfully when status is PENDING_REVIEW")
    void testApproveTest_Success() {
        testEntity.setStatus(TestStatus.PENDING_REVIEW);
        Account admin = Account.builder().id(99L).email("admin@trektoeic.vn").build();

        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(accountRepository.findById(99L)).thenReturn(Optional.of(admin));
        when(testRepository.save(any(ToeicTest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ToeicTestResponse res = testService.approveTest(1L, 99L);

        assertThat(res).isNotNull();
        assertThat(testEntity.getStatus()).isEqualTo(TestStatus.APPROVED);
        assertThat(testEntity.getApprovedBy()).isEqualTo(admin);
        assertThat(testEntity.getApprovedAt()).isNotNull();
        assertThat(testEntity.getRejectionReason()).isNull();
        verify(testRepository).save(testEntity);
    }

    @Test
    @DisplayName("Should throw exception when approve test with status other than PENDING_REVIEW")
    void testApproveTest_InvalidStatus_ThrowsException() {
        testEntity.setStatus(TestStatus.DRAFT);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        assertThatThrownBy(() -> testService.approveTest(1L, 99L))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEST_INVALID_STATUS_TRANSITION);
    }

    @Test
    @DisplayName("Should reject test with reason successfully when status is PENDING_REVIEW")
    void testRejectTest_Success() {
        testEntity.setStatus(TestStatus.PENDING_REVIEW);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testRepository.save(any(ToeicTest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RejectTestRequest req = RejectTestRequest.builder()
                .rejectionReason("Cần chỉnh sửa lại audio Part 1")
                .build();

        ToeicTestResponse res = testService.rejectTest(1L, req, 99L);

        assertThat(res).isNotNull();
        assertThat(testEntity.getStatus()).isEqualTo(TestStatus.REJECTED);
        assertThat(testEntity.getRejectionReason()).isEqualTo("Cần chỉnh sửa lại audio Part 1");
        verify(testRepository).save(testEntity);
    }

    @Test
    @DisplayName("Should throw exception when rejecting test without reason")
    void testRejectTest_MissingReason_ThrowsException() {
        testEntity.setStatus(TestStatus.PENDING_REVIEW);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));

        RejectTestRequest req = RejectTestRequest.builder()
                .rejectionReason("   ")
                .build();

        assertThatThrownBy(() -> testService.rejectTest(1L, req, 99L))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEST_REJECTION_REASON_REQUIRED);
    }

    @Test
    @DisplayName("Should publish test successfully")
    void testPublishTest_Success() {
        testEntity.setStatus(TestStatus.APPROVED);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testRepository.save(any(ToeicTest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ToeicTestResponse res = testService.publishTest(1L);

        assertThat(res).isNotNull();
        assertThat(testEntity.getStatus()).isEqualTo(TestStatus.PUBLISHED);
        verify(testRepository).save(testEntity);
    }

    @Test
    @DisplayName("Should archive published test successfully")
    void testArchiveTest_Success() {
        testEntity.setStatus(TestStatus.PUBLISHED);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testRepository.save(any(ToeicTest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ToeicTestResponse res = testService.archiveTest(1L);

        assertThat(res).isNotNull();
        assertThat(testEntity.getStatus()).isEqualTo(TestStatus.ARCHIVED);
        verify(testRepository).save(testEntity);
    }

    @Test
    @DisplayName("Should unarchive archived test successfully")
    void testUnarchiveTest_Success() {
        testEntity.setStatus(TestStatus.ARCHIVED);
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testRepository.save(any(ToeicTest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ToeicTestResponse res = testService.unarchiveTest(1L);

        assertThat(res).isNotNull();
        assertThat(testEntity.getStatus()).isEqualTo(TestStatus.PUBLISHED);
        verify(testRepository).save(testEntity);
    }

    @Test
    @DisplayName("Should mask answers, explanations, and transcripts in preview paper")
    void testGetExamPaperPreview_MasksAnswersAndExplanations() {
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(List.of(testQuestionItem));

        ToeicTestDetailResponse res = testService.getExamPaperPreview(1L);

        assertThat(res).isNotNull();
        assertThat(res.getQuestions()).hasSize(1);
        assertThat(res.getQuestions().get(0).getQuestion().getCorrectOption()).isNull();
        assertThat(res.getQuestions().get(0).getQuestion().getExplanation()).isNull();
        assertThat(res.getQuestions().get(0).getQuestion().getTranscript()).isNull();
        assertThat(res.getQuestions().get(0).getQuestion().getQuestionText()).isEqualTo("Sample Question");
    }
}
