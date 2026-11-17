package com.phungvanlong.trektoeic.question;

import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionFilterRequest;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.service.impl.QuestionServiceImpl;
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
class QuestionServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private QuestionPassageRepository passageRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private QuestionMapper questionMapper = new QuestionMapper();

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
                .explanation("Sau will dùng V-bare")
                .build();

        question2 = Question.builder()
                .id(7L)
                .questionCode("ETS2018-T1-Q7")
                .partNumber((short) 2)
                .questionText("Where is the meeting?")
                .optionA("In room 201")
                .optionB("At 3 PM")
                .optionC("Yes, it is")
                .optionD(null)
                .correctOption("A")
                .difficulty(DifficultyLevel.HARD)
                .explanation("Hỏi Where")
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
                .explanation("Sau will dùng V-bare")
                .build();

        when(questionRepository.save(any(Question.class))).thenReturn(question5);

        QuestionResponse response = questionService.createQuestion(req, null);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(101L);
        assertThat(response.getOptionD()).isEqualTo("reviews");
        assertThat(response.getPartNumber()).isEqualTo((short) 5);
        verify(questionRepository).save(any(Question.class));
    }

    @Test
    @DisplayName("Should nullify option D for Part 2 questions")
    void testCreateQuestion_Part2_OptionDNullified() {
        CreateQuestionRequest req = CreateQuestionRequest.builder()
                .questionCode("ETS2018-T1-Q7")
                .partNumber((short) 2)
                .questionText("Where is the meeting?")
                .optionA("In room 201")
                .optionB("At 3 PM")
                .optionC("Yes, it is")
                .optionD("Invalid Option D")
                .correctOption("A")
                .difficulty(DifficultyLevel.HARD)
                .explanation("Hỏi Where")
                .build();

        when(questionRepository.save(any(Question.class))).thenReturn(question2);

        QuestionResponse response = questionService.createQuestion(req, null);

        assertThat(response).isNotNull();
        assertThat(response.getOptionD()).isNull();
        assertThat(response.getPartNumber()).isEqualTo((short) 2);
    }

    @Test
    @DisplayName("Should retrieve question by ID")
    void testGetQuestionById_Success() {
        when(questionRepository.findById(101L)).thenReturn(Optional.of(question5));

        QuestionResponse response = questionService.getQuestionById(101L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(101L);
        assertThat(response.getQuestionCode()).isEqualTo("ETS2018-T1-Q101");
    }

    @Test
    @DisplayName("Should filter questions with Specification")
    void testFilterQuestions_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        when(questionRepository.findAll(org.mockito.ArgumentMatchers.<Specification<Question>>any(), any(Pageable.class)))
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
        when(questionRepository.findById(101L)).thenReturn(Optional.of(question5));

        questionService.deleteQuestion(101L);

        assertThat(question5.isDeleted()).isTrue();
        verify(questionRepository).save(question5);
    }
}
