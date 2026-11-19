package com.phungvanlong.trektoeic.question;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionImportBatch;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.repository.QuestionImportBatchRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.impl.QuestionSeedServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionSeedServiceTest {

    @Mock
    private QuestionPassageRepository passageRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ToeicTestRepository testRepository;

    @Mock
    private TestQuestionRepository testQuestionRepository;

    @Mock
    private QuestionImportBatchRepository batchRepository;

    @Mock
    private com.phungvanlong.trektoeic.question.repository.TestSeriesRepository seriesRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private QuestionSeedServiceImpl seedService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(seedService, "dataPath", "d:/TREK_TOEIC/DeThi_Toeic");
    }

    @Test
    @DisplayName("Should seed ETS 2018 Test 1 successfully with 200 questions")
    void testSeedSingleTest_ETS2018_Test1() {
        when(testRepository.existsByTestCode("ETS2018-T1")).thenReturn(false);

        ToeicTest mockTest = ToeicTest.builder()
                .id(1L)
                .testCode("ETS2018-T1")
                .title("ETS 2018 Test 1")
                .status(TestStatus.PUBLISHED)
                .build();
        when(testRepository.save(any(ToeicTest.class))).thenReturn(mockTest);

        QuestionPassage mockPassage = QuestionPassage.builder()
                .id(10L)
                .partNumber((short) 1)
                .passageType(PassageType.ARTICLE)
                .build();
        when(passageRepository.save(any(QuestionPassage.class))).thenReturn(mockPassage);

        when(questionRepository.findByQuestionCode(any())).thenReturn(Optional.empty());
        when(questionRepository.save(any(Question.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(testQuestionRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(batchRepository.save(any(QuestionImportBatch.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, Object> result = seedService.seedSingleTest("ets 2018", (short) 1);

        assertThat(result.get("status")).isEqualTo("SUCCESS");
        assertThat(result.get("testCode")).isEqualTo("ETS2018-T1");
        assertThat(result.get("questionsImported")).isEqualTo(200);

        verify(testRepository).save(any(ToeicTest.class));
        verify(passageRepository, atLeastOnce()).save(any(QuestionPassage.class));
        verify(questionRepository, atLeastOnce()).save(any(Question.class));
        verify(testQuestionRepository).saveAll(any());
        verify(batchRepository).save(any(QuestionImportBatch.class));
    }

    @Test
    @DisplayName("Should skip when test already exists")
    void testSeedSingleTest_AlreadyExists() {
        when(testRepository.existsByTestCode("ETS2018-T1")).thenReturn(true);

        Map<String, Object> result = seedService.seedSingleTest("ets 2018", (short) 1);

        assertThat(result.get("status")).isEqualTo("ALREADY_EXISTS");
        assertThat(result.get("testCode")).isEqualTo("ETS2018-T1");
    }

    @Test
    @DisplayName("Should return stats summary")
    void testGetStats() {
        when(testRepository.count()).thenReturn(10L);
        when(questionRepository.countByIsDeletedFalse()).thenReturn(2000L);
        when(passageRepository.count()).thenReturn(350L);
        when(batchRepository.count()).thenReturn(10L);

        Map<String, Object> stats = seedService.getStats();

        assertThat(stats.get("totalTests")).isEqualTo(10L);
        assertThat(stats.get("totalQuestions")).isEqualTo(2000L);
        assertThat(stats.get("totalPassages")).isEqualTo(350L);
    }
}
