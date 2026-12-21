package com.phungvanlong.trektoeic.question;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.question.dto.request.CreatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.request.PassageFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdatePassageRequest;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.service.impl.QuestionPassageServiceImpl;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionPassageServiceTest {

    @Mock
    private QuestionPassageRepository passageRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private QuestionMapper questionMapper = org.mapstruct.factory.Mappers.getMapper(QuestionMapper.class);

    @InjectMocks
    private QuestionPassageServiceImpl passageService;

    private QuestionPassage passage;

    @BeforeEach
    void setUp() {
        passage = QuestionPassage.builder()
                .id(1L)
                .passageCode("PAS-001")
                .partNumber((short) 3)
                .passageTitle("Questions 32-34 refer to conversation")
                .passageText("Hello, could you help me?")
                .audioUrl("http://audio.url/test.mp3")
                .passageType(PassageType.CONVERSATION)
                .build();
    }

    @Test
    @DisplayName("Should create passage successfully")
    void testCreatePassage_Success() {
        CreatePassageRequest req = CreatePassageRequest.builder()
                .passageCode("PAS-001")
                .partNumber((short) 3)
                .passageTitle("Questions 32-34")
                .passageText("Hello")
                .audioUrl("http://audio.url/test.mp3")
                .passageType(PassageType.CONVERSATION)
                .build();

        when(passageRepository.existsByPassageCodeAndIsDeletedFalse("PAS-001")).thenReturn(false);
        when(passageRepository.save(any(QuestionPassage.class))).thenReturn(passage);

        QuestionPassageResponse response = passageService.createPassage(req, null);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getPassageCode()).isEqualTo("PAS-001");
        assertThat(response.getPartNumber()).isEqualTo((short) 3);
        verify(passageRepository).save(any(QuestionPassage.class));
    }

    @Test
    @DisplayName("Should retrieve passage by ID")
    void testGetPassageById_Success() {
        when(passageRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(passage));

        QuestionPassageResponse response = passageService.getPassageById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getPassageType()).isEqualTo(PassageType.CONVERSATION);
    }

    @Test
    @DisplayName("Should retrieve passage detail with associated questions")
    void testGetPassageDetail_Success() {
        Question q1 = Question.builder()
                .id(10L)
                .questionCode("Q-10")
                .partNumber((short) 3)
                .questionNumberInPart((short) 1)
                .questionText("Where does the conversation take place?")
                .correctOption("A")
                .explanation("The speaker clearly mentions the train station.")
                .build();

        when(passageRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(passage));
        when(questionRepository.findByPassageIdAndIsDeletedFalseOrderByQuestionNumberInPartAsc(1L)).thenReturn(List.of(q1));

        QuestionPassageDetailResponse detail = passageService.getPassageDetail(1L);

        assertThat(detail).isNotNull();
        assertThat(detail.getId()).isEqualTo(1L);
        assertThat(detail.getQuestions()).hasSize(1);
        assertThat(detail.getQuestions().get(0).getQuestionCode()).isEqualTo("Q-10");
    }

    @Test
    @DisplayName("Should update passage successfully")
    void testUpdatePassage_Success() {
        UpdatePassageRequest req = UpdatePassageRequest.builder()
                .passageTitle("Updated Title")
                .passageText("Updated Text")
                .build();

        when(passageRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(passage));
        when(passageRepository.save(any(QuestionPassage.class))).thenReturn(passage);

        QuestionPassageResponse res = passageService.updatePassage(1L, req);

        assertThat(res).isNotNull();
        assertThat(passage.getPassageTitle()).isEqualTo("Updated Title");
        assertThat(passage.getPassageText()).isEqualTo("Updated Text");
    }

    @Test
    @DisplayName("Should filter passages with pagination")
    void testFilterPassages_Success() {
        PassageFilterRequest filter = PassageFilterRequest.builder()
                .partNumber((short) 3)
                .build();
        Pageable pageable = PageRequest.of(0, 10);
        Page<QuestionPassage> page = new PageImpl<>(List.of(passage), pageable, 1);

        when(passageRepository.findAll(ArgumentMatchers.<Specification<QuestionPassage>>any(), any(Pageable.class))).thenReturn(page);

        Page<QuestionPassageResponse> result = passageService.filterPassages(filter, pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("Should retrieve passages by part number")
    void testGetPassagesByPart_Success() {
        when(passageRepository.findByPartNumberAndIsDeletedFalse((short) 3)).thenReturn(List.of(passage));

        List<QuestionPassageResponse> list = passageService.getPassagesByPart((short) 3);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).getPartNumber()).isEqualTo((short) 3);
    }

    @Test
    @DisplayName("Should soft delete passage and cascade to associated questions")
    void testDeletePassage_Success() {
        Question q1 = Question.builder()
                .id(10L)
                .questionCode("Q-10")
                .build();
        q1.setDeleted(false);

        when(passageRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(passage));
        when(questionRepository.findByPassageIdAndIsDeletedFalseOrderByQuestionNumberInPartAsc(1L)).thenReturn(List.of(q1));

        passageService.deletePassage(1L);

        assertThat(passage.isDeleted()).isTrue();
        assertThat(q1.isDeleted()).isTrue();
        verify(passageRepository).save(passage);
        verify(questionRepository).saveAll(List.of(q1));
    }
}
