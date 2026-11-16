package com.phungvanlong.trektoeic.question;

import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.AddTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateRandomTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionOrderItem;
import com.phungvanlong.trektoeic.question.dto.request.RandomTestGenerateRequest;
import com.phungvanlong.trektoeic.question.dto.request.ReorderTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.ToeicTestFilterRequest;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.PassageType;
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
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
    private QuestionMapper questionMapper = new QuestionMapper();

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
        Question q3a = Question.builder().id(31L).partNumber((short) 3).passage(p3).questionNumberInPart((short) 1).build();
        Question q3b = Question.builder().id(32L).partNumber((short) 3).passage(p3).questionNumberInPart((short) 2).build();
        Question q3c = Question.builder().id(33L).partNumber((short) 3).passage(p3).questionNumberInPart((short) 3).build();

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
        when(testQuestionRepository.findFirstByTestIdOrderByDisplayOrderDesc(1L)).thenReturn(Optional.of(testQuestionItem));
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
        when(testRepository.findAll(org.mockito.ArgumentMatchers.<Specification<ToeicTest>>any(), any(Pageable.class)))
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
}
