package com.phungvanlong.trektoeic.question;

import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.question.dto.request.CreatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageResponse;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.service.impl.QuestionPassageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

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
    private AccountRepository accountRepository;

    @Spy
    private QuestionMapper questionMapper = new QuestionMapper();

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
        when(passageRepository.findById(1L)).thenReturn(Optional.of(passage));

        QuestionPassageResponse response = passageService.getPassageById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getPassageType()).isEqualTo(PassageType.CONVERSATION);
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
    @DisplayName("Should soft delete passage")
    void testDeletePassage_Success() {
        when(passageRepository.findById(1L)).thenReturn(Optional.of(passage));

        passageService.deletePassage(1L);

        assertThat(passage.isDeleted()).isTrue();
        verify(passageRepository).save(passage);
    }
}
