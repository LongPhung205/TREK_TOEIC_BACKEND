package com.phungvanlong.trektoeic.question;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.CreateGroupedQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateQuestionRequest;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionImportBatchRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.impl.QuestionServiceImpl;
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

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.util.Map;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

        @Mock
        private QuestionRepository questionRepository;

        @Mock
        private QuestionPassageRepository passageRepository;

        @Mock
        private ToeicTestRepository testRepository;

        @Mock
        private QuestionImportBatchRepository batchRepository;

        @Mock
        private AccountRepository accountRepository;

        @Spy
        private QuestionMapper questionMapper = org.mapstruct.factory.Mappers.getMapper(QuestionMapper.class);

        @InjectMocks
        private QuestionServiceImpl questionService;

        private Question question5;
        private Question question2;
        private QuestionPassage passage;

        @BeforeEach
        void setUp() {
                passage = QuestionPassage.builder()
                                .id(10L)
                                .passageCode("PAS-32")
                                .partNumber((short) 3)
                                .audioUrl("http://audio.url/p3.mp3")
                                .passageType(PassageType.CONVERSATION)
                                .build();

                question5 = Question.builder()
                                .id(101L)
                                .questionCode("ETS2018-T1-Q101")
                                .partNumber((short) 5)
                                .questionText("Ms. Smith will ------- the report.")
                                .optionA("review")
                                .optionB("reviewing")
                                .optionC("reviewed")
                                .optionD("reviews")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.EASY)
                                .explanation("Sau will dùng V-bare theo đúng cấu trúc thì tương lai đơn.")
                                .build();

                question2 = Question.builder()
                                .id(7L)
                                .questionCode("ETS2018-T1-Q7")
                                .partNumber((short) 2)
                                .questionText("Where is the meeting?")
                                .audioUrl("http://audio.url/q7.mp3")
                                .optionA("In room 201")
                                .optionB("At 3 PM")
                                .optionC("Yes, it is")
                                .optionD(null)
                                .correctOption("A")
                                .difficulty(DifficultyLevel.HARD)
                                .explanation("Hỏi Where hỏi địa điểm nên chọn phòng 201.")
                                .build();
        }

        @Test
        @DisplayName("Should create single Part 5 question with 4 options")
        void testCreateQuestion_Part5() {
                CreateQuestionRequest req = CreateQuestionRequest.builder()
                                .questionCode("ETS2018-T1-Q101")
                                .partNumber((short) 5)
                                .questionText("Ms. Smith will ------- the report.")
                                .optionA("review")
                                .optionB("reviewing")
                                .optionC("reviewed")
                                .optionD("reviews")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.EASY)
                                .explanation("Sau will dùng V-bare theo đúng cấu trúc thì tương lai đơn.")
                                .build();

                when(questionRepository.existsByQuestionCodeAndIsDeletedFalse("ETS2018-T1-Q101")).thenReturn(false);
                when(questionRepository.save(any(Question.class))).thenReturn(question5);

                QuestionResponse response = questionService.createQuestion(req, null);

                assertThat(response).isNotNull();
                assertThat(response.getId()).isEqualTo(101L);
                assertThat(response.getOptionD()).isEqualTo("reviews");
                assertThat(response.getPartNumber()).isEqualTo((short) 5);
                verify(questionRepository).save(any(Question.class));
        }

        @Test
        @DisplayName("Should reject Part 1 question without image or audio")
        void testCreateQuestion_Part1_Validation() {
                CreateQuestionRequest reqNoImage = CreateQuestionRequest.builder()
                                .partNumber((short) 1)
                                .audioUrl("http://audio.url/p1.mp3")
                                .optionA("A").optionB("B").optionC("C").optionD("D")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.EASY)
                                .explanation("Giải thích chi tiết Part 1 phải dài hơn 20 ký tự.")
                                .build();

                assertThatThrownBy(() -> questionService.createQuestion(reqNoImage, null))
                                .isInstanceOf(AppException.class)
                                .hasMessageContaining(ErrorCode.QUESTION_IMAGE_REQUIRED.getMessage());

                CreateQuestionRequest reqNoAudio = CreateQuestionRequest.builder()
                                .partNumber((short) 1)
                                .imageUrl("http://img.url/p1.jpg")
                                .optionA("A").optionB("B").optionC("C").optionD("D")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.EASY)
                                .explanation("Giải thích chi tiết Part 1 phải dài hơn 20 ký tự.")
                                .build();

                assertThatThrownBy(() -> questionService.createQuestion(reqNoAudio, null))
                                .isInstanceOf(AppException.class)
                                .hasMessageContaining(ErrorCode.QUESTION_AUDIO_REQUIRED.getMessage());
        }

        @Test
        @DisplayName("Should reject Part 2 question if Option D is provided")
        void testCreateQuestion_Part2_OptionDNotAllowed() {
                CreateQuestionRequest req = CreateQuestionRequest.builder()
                                .questionCode("ETS2018-T1-Q7")
                                .partNumber((short) 2)
                                .audioUrl("http://audio.url/q7.mp3")
                                .questionText("Where is the meeting?")
                                .optionA("In room 201")
                                .optionB("At 3 PM")
                                .optionC("Yes, it is")
                                .optionD("Invalid Option D")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.HARD)
                                .explanation("Hỏi Where hỏi địa điểm nên chọn phòng 201.")
                                .build();

                assertThatThrownBy(() -> questionService.createQuestion(req, null))
                                .isInstanceOf(AppException.class)
                                .hasMessageContaining(ErrorCode.QUESTION_PART2_OPTION_D_NOT_ALLOWED.getMessage());
        }

        @Test
        @DisplayName("Should reject Part 2 question if correctOption is D")
        void testCreateQuestion_Part2_InvalidCorrectOption() {
                CreateQuestionRequest req = CreateQuestionRequest.builder()
                                .questionCode("ETS2018-T1-Q7")
                                .partNumber((short) 2)
                                .audioUrl("http://audio.url/q7.mp3")
                                .questionText("Where is the meeting?")
                                .optionA("In room 201")
                                .optionB("At 3 PM")
                                .optionC("Yes, it is")
                                .correctOption("D")
                                .difficulty(DifficultyLevel.HARD)
                                .explanation("Hỏi Where hỏi địa điểm nên chọn phòng 201.")
                                .build();

                assertThatThrownBy(() -> questionService.createQuestion(req, null))
                                .isInstanceOf(AppException.class)
                                .hasMessageContaining(ErrorCode.QUESTION_PART2_INVALID_CORRECT_OPTION.getMessage());
        }

        @Test
        @DisplayName("Should reject Part 3 question if passage is missing")
        void testCreateQuestion_Part3_RequiresPassage() {
                CreateQuestionRequest req = CreateQuestionRequest.builder()
                                .partNumber((short) 3)
                                .optionA("A").optionB("B").optionC("C").optionD("D")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.MEDIUM)
                                .explanation("Giải thích chi tiết Part 3 phải dài hơn 20 ký tự.")
                                .build();

                assertThatThrownBy(() -> questionService.createQuestion(req, null))
                                .isInstanceOf(AppException.class)
                                .hasMessageContaining(ErrorCode.QUESTION_PASSAGE_REQUIRED.getMessage());
        }

        @Test
        @DisplayName("Should reject question if explanation is shorter than 20 characters")
        void testCreateQuestion_ExplanationTooShort() {
                CreateQuestionRequest req = CreateQuestionRequest.builder()
                                .partNumber((short) 5)
                                .optionA("A").optionB("B").optionC("C").optionD("D")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.EASY)
                                .explanation("Quá ngắn")
                                .build();

                assertThatThrownBy(() -> questionService.createQuestion(req, null))
                                .isInstanceOf(AppException.class)
                                .hasMessageContaining(ErrorCode.QUESTION_EXPLANATION_TOO_SHORT.getMessage());
        }

        @Test
        @DisplayName("Should create grouped question in passage successfully")
        void testCreateGroupedQuestion_Success() {
                CreateGroupedQuestionRequest req = CreateGroupedQuestionRequest.builder()
                                .questionNumberInPart((short) 1)
                                .questionText("What are the speakers discussing?")
                                .optionA("A new product").optionB("A contract").optionC("A meeting")
                                .optionD("A schedule")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.MEDIUM)
                                .explanation("Người nói nhắc đến sản phẩm mới trong đoạn đầu hội thoại.")
                                .build();

                when(passageRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(passage));
                when(questionRepository.save(any(Question.class))).thenAnswer(invocation -> {
                        Question q = invocation.getArgument(0);
                        q.setId(50L);
                        return q;
                });

                QuestionResponse response = questionService.createGroupedQuestion(10L, req, null);

                assertThat(response).isNotNull();
                assertThat(response.getId()).isEqualTo(50L);
                assertThat(response.getPartNumber()).isEqualTo((short) 3);
                verify(questionRepository).save(any(Question.class));
        }

        @Test
        @DisplayName("Should update question successfully")
        void testUpdateQuestion_Success() {
                UpdateQuestionRequest req = UpdateQuestionRequest.builder()
                                .partNumber((short) 5)
                                .questionText("Updated question text here")
                                .optionA("newA").optionB("newB").optionC("newC").optionD("newD")
                                .correctOption("B")
                                .difficulty(DifficultyLevel.HARD)
                                .explanation("Giải thích cập nhật mới đã dài hơn hai mươi ký tự.")
                                .build();

                when(questionRepository.findByIdAndIsDeletedFalse(101L)).thenReturn(Optional.of(question5));
                when(questionRepository.save(any(Question.class))).thenReturn(question5);

                QuestionResponse response = questionService.updateQuestion(101L, req);

                assertThat(response).isNotNull();
                assertThat(question5.getQuestionText()).isEqualTo("Updated question text here");
                assertThat(question5.getCorrectOption()).isEqualTo("B");
        }

        @Test
        @DisplayName("Should retrieve question by ID")
        void testGetQuestionById_Success() {
                when(questionRepository.findByIdAndIsDeletedFalse(101L)).thenReturn(Optional.of(question5));

                QuestionResponse response = questionService.getQuestionById(101L);

                assertThat(response).isNotNull();
                assertThat(response.getId()).isEqualTo(101L);
                assertThat(response.getQuestionCode()).isEqualTo("ETS2018-T1-Q101");
        }

        @Test
        @DisplayName("Should filter questions with Specification")
        void testFilterQuestions_Success() {
                Pageable pageable = PageRequest.of(0, 10);
                when(questionRepository.findAll(ArgumentMatchers.<Specification<Question>>any(),
                                any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(question5), pageable, 1));

                QuestionFilterRequest filter = QuestionFilterRequest.builder()
                                .partNumber((short) 5)
                                .difficulty(DifficultyLevel.EASY)
                                .keyword("report")
                                .build();

                Page<QuestionResponse> page = questionService.filterQuestions(filter, pageable);

                assertThat(page.getTotalElements()).isEqualTo(1);
                assertThat(page.getContent().get(0).getQuestionCode()).isEqualTo("ETS2018-T1-Q101");
        }

        @Test
        @DisplayName("Should soft delete question")
        void testDeleteQuestion_Success() {
                when(questionRepository.findByIdAndIsDeletedFalse(101L)).thenReturn(Optional.of(question5));

                questionService.deleteQuestion(101L);

                assertThat(question5.isDeleted()).isTrue();
                verify(questionRepository).save(question5);
        }

        @Test
        @DisplayName("Should return stats summary from repositories")
        void testGetStats() {
                when(testRepository.count()).thenReturn(10L);
                when(questionRepository.countByIsDeletedFalse()).thenReturn(2000L);
                when(passageRepository.count()).thenReturn(350L);
                when(batchRepository.count()).thenReturn(10L);

                Map<String, Object> stats = questionService.getStats();

                assertThat(stats.get("totalTests")).isEqualTo(10L);
                assertThat(stats.get("totalQuestions")).isEqualTo(2000L);
                assertThat(stats.get("totalPassages")).isEqualTo(350L);
                assertThat(stats.get("totalBatches")).isEqualTo(10L);
        }
}
