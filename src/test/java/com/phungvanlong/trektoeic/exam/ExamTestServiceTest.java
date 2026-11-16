package com.phungvanlong.trektoeic.exam;

import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.exam.dto.request.CreateToeicTestRequest;
import com.phungvanlong.trektoeic.exam.dto.request.ToeicTestFilterRequest;
import com.phungvanlong.trektoeic.exam.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.exam.dto.response.ToeicTestResponse;
import com.phungvanlong.trektoeic.exam.entity.Question;
import com.phungvanlong.trektoeic.exam.entity.TestQuestion;
import com.phungvanlong.trektoeic.exam.entity.ToeicTest;
import com.phungvanlong.trektoeic.exam.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.exam.enums.TestStatus;
import com.phungvanlong.trektoeic.exam.enums.TestType;
import com.phungvanlong.trektoeic.exam.mapper.ExamMapper;
import com.phungvanlong.trektoeic.exam.repository.QuestionRepository;
import com.phungvanlong.trektoeic.exam.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.exam.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.exam.service.ExamTestService;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamTestServiceTest {

    @Mock
    private ToeicTestRepository testRepository;

    @Mock
    private TestQuestionRepository testQuestionRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private ExamMapper examMapper = new ExamMapper();

    @InjectMocks
    private ExamTestService testService;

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
                .explanation("Exp")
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
    @DisplayName("Should create ToeicTest successfully")
    void testCreateTest_Success() {
        CreateToeicTestRequest req = CreateToeicTestRequest.builder()
                .testCode("ETS2018-T1")
                .title("ETS 2018 Test 1")
                .testType(TestType.FULL_TEST)
                .totalQuestions((short) 200)
                .durationMinutes((short) 120)
                .series("ETS 2018")
                .testNumber((short) 1)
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
    @DisplayName("Should get test detail with assigned questions")
    void testGetTestDetail_Success() {
        when(testRepository.findById(1L)).thenReturn(Optional.of(testEntity));
        when(testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(1L)).thenReturn(List.of(testQuestionItem));

        ToeicTestDetailResponse detail = testService.getTestDetail(1L);

        assertThat(detail).isNotNull();
        assertThat(detail.getTest().getTestCode()).isEqualTo("ETS2018-T1");
        assertThat(detail.getQuestions()).hasSize(1);
        assertThat(detail.getQuestions().get(0).getDisplayOrder()).isEqualTo((short) 1);
        assertThat(detail.getQuestions().get(0).getSection()).isEqualTo("LISTENING");
    }

    @Test
    @DisplayName("Should filter tests with Specification")
    void testFilterTests_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        when(testRepository.findAll(org.mockito.ArgumentMatchers.<Specification<ToeicTest>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(testEntity), pageable, 1));

        ToeicTestFilterRequest filter = ToeicTestFilterRequest.builder()
                .series("ETS 2018")
                .status(TestStatus.DRAFT)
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
