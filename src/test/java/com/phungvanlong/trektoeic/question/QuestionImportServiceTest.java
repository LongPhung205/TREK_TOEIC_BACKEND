package com.phungvanlong.trektoeic.question;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.question.dto.response.QuestionImportBatchResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionImportBatch;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionImportBatchRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.impl.QuestionImportServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionImportServiceTest {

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
    private AccountRepository accountRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @Spy
    private QuestionMapper questionMapper = org.mapstruct.factory.Mappers.getMapper(QuestionMapper.class);

    @InjectMocks
    private QuestionImportServiceImpl importService;

    private String validJson;

    @BeforeEach
    void setUp() {
        validJson = """
                [
                  {
                    "part_name": "Part 1",
                    "question_groups": [
                      {
                        "group_title": "Photographs",
                        "audio_url": "http://audio.url/p1.mp3",
                        "images": ["http://img.url/p1.jpg"],
                        "sub_questions": [
                          {
                            "question_index": 1,
                            "title": "Look at the picture",
                            "right_answer": "A",
                            "difficulty": "Easy",
                            "explanation": "He is walking along the street.",
                            "choices": [
                              {"choice": "A", "text": "He is walking."},
                              {"choice": "B", "text": "He is driving."},
                              {"choice": "C", "text": "He is running."},
                              {"choice": "D", "text": "He is sitting."}
                            ]
                          }
                        ]
                      }
                    ]
                  },
                  {
                    "part_name": "Part 2",
                    "question_groups": [
                      {
                        "group_title": "Question-Response",
                        "audio_url": "http://audio.url/p2.mp3",
                        "sub_questions": [
                          {
                            "question_index": 7,
                            "title": "Where is the meeting?",
                            "right_answer": "B",
                            "difficulty": "Medium",
                            "explanation": "In room 204.",
                            "choices": [
                              {"choice": "A", "text": "At noon."},
                              {"choice": "B", "text": "In room 204."},
                              {"choice": "C", "text": "Yes, it is."}
                            ]
                          }
                        ]
                      }
                    ]
                  }
                ]
                """;
    }

    @Test
    @DisplayName("Should import questions from valid JSON file and create test")
    void testImportQuestionsFromJson_Success() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "questions.json", "application/json", validJson.getBytes());

        when(testRepository.findByTestCode("ETS-T1")).thenReturn(Optional.empty());
        when(testRepository.save(any(ToeicTest.class))).thenAnswer(i -> {
            ToeicTest t = i.getArgument(0);
            t.setId(1L);
            return t;
        });

        when(passageRepository.save(any(QuestionPassage.class))).thenAnswer(i -> {
            QuestionPassage p = i.getArgument(0);
            p.setId(10L);
            return p;
        });

        when(questionRepository.save(any(Question.class))).thenAnswer(i -> {
            Question q = i.getArgument(0);
            q.setId(100L);
            return q;
        });

        when(testQuestionRepository.save(any(TestQuestion.class))).thenAnswer(i -> i.getArgument(0));

        when(batchRepository.save(any(QuestionImportBatch.class))).thenAnswer(i -> {
            QuestionImportBatch b = i.getArgument(0);
            b.setId(1L);
            return b;
        });

        QuestionImportBatchResponse response = importService.importQuestionsFromJson(
                file, "ETS", (short) 1, "ETS Test 1", false, true, null);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getTotalRows()).isEqualTo(2);
        assertThat(response.getSuccessfulRows()).isEqualTo(2);
        assertThat(response.getFailedRows()).isEqualTo(0);
        verify(batchRepository).save(any(QuestionImportBatch.class));
    }

    @Test
    @DisplayName("Should throw exception when file is empty")
    void testImportQuestions_EmptyFile() {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.json", "application/json", new byte[0]);

        assertThatThrownBy(() -> importService.importQuestionsFromJson(
                emptyFile, "ETS", (short) 1, null, true, true, null))
                .isInstanceOf(AppException.class)
                .hasMessageContaining(ErrorCode.IMPORT_FILE_EMPTY.getMessage());
    }

    @Test
    @DisplayName("Should throw exception when JSON is not an array")
    void testImportQuestions_InvalidJsonStructure() {
        MockMultipartFile invalidFile = new MockMultipartFile(
                "file", "invalid.json", "application/json", "{\"test\": 123}".getBytes());

        assertThatThrownBy(() -> importService.importQuestionsFromJson(
                invalidFile, "ETS", (short) 1, null, true, true, null))
                .isInstanceOf(AppException.class)
                .hasMessageContaining(ErrorCode.IMPORT_JSON_INVALID_FORMAT.getMessage());
    }
}
