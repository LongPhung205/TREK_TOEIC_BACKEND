package com.phungvanlong.trektoeic.exam.mapper;

import com.phungvanlong.trektoeic.exam.dto.response.QuestionImportBatchResponse;
import com.phungvanlong.trektoeic.exam.dto.response.QuestionPassageResponse;
import com.phungvanlong.trektoeic.exam.dto.response.QuestionResponse;
import com.phungvanlong.trektoeic.exam.dto.response.TestQuestionItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.exam.dto.response.ToeicTestResponse;
import com.phungvanlong.trektoeic.exam.entity.Question;
import com.phungvanlong.trektoeic.exam.entity.QuestionImportBatch;
import com.phungvanlong.trektoeic.exam.entity.QuestionPassage;
import com.phungvanlong.trektoeic.exam.entity.TestQuestion;
import com.phungvanlong.trektoeic.exam.entity.ToeicTest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Entity to DTO mapper for Exam domain.
 */
@Component
public class ExamMapper {

    public QuestionPassageResponse toPassageResponse(QuestionPassage passage) {
        if (passage == null) {
            return null;
        }

        Long createdById = null;
        String createdByName = null;
        if (passage.getCreatedBy() != null) {
            createdById = passage.getCreatedBy().getId();
            if (passage.getCreatedBy().getUserProfile() != null) {
                createdByName = passage.getCreatedBy().getUserProfile().getFullName();
            }
        }

        int questionCount = passage.getQuestions() != null ? passage.getQuestions().size() : 0;

        return QuestionPassageResponse.builder()
                .id(passage.getId())
                .passageCode(passage.getPassageCode())
                .partNumber(passage.getPartNumber())
                .passageTitle(passage.getPassageTitle())
                .passageText(passage.getPassageText())
                .audioUrl(passage.getAudioUrl())
                .imageUrls(passage.getImageUrls() != null ? new ArrayList<>(passage.getImageUrls()) : Collections.emptyList())
                .passageType(passage.getPassageType())
                .createdById(createdById)
                .createdByName(createdByName)
                .createdAt(passage.getCreatedAt())
                .updatedAt(passage.getUpdatedAt())
                .questionCount(questionCount)
                .build();
    }

    public QuestionResponse toQuestionResponse(Question question) {
        if (question == null) {
            return null;
        }

        Long passageId = question.getPassage() != null ? question.getPassage().getId() : null;

        Long createdById = null;
        String createdByName = null;
        if (question.getCreatedBy() != null) {
            createdById = question.getCreatedBy().getId();
            if (question.getCreatedBy().getUserProfile() != null) {
                createdByName = question.getCreatedBy().getUserProfile().getFullName();
            }
        }

        return QuestionResponse.builder()
                .id(question.getId())
                .questionCode(question.getQuestionCode())
                .passageId(passageId)
                .partNumber(question.getPartNumber())
                .questionNumberInPart(question.getQuestionNumberInPart())
                .questionText(question.getQuestionText())
                .audioUrl(question.getAudioUrl())
                .imageUrl(question.getImageUrl())
                .optionA(question.getOptionA())
                .optionB(question.getOptionB())
                .optionC(question.getOptionC())
                .optionD(question.getOptionD())
                .correctOption(question.getCorrectOption())
                .difficulty(question.getDifficulty())
                .questionType(question.getQuestionType())
                .topicTag(question.getTopicTag())
                .targetScoreRange(question.getTargetScoreRange())
                .explanation(question.getExplanation())
                .transcript(question.getTranscript())
                .createdById(createdById)
                .createdByName(createdByName)
                .createdAt(question.getCreatedAt())
                .updatedAt(question.getUpdatedAt())
                .build();
    }

    public ToeicTestResponse toTestResponse(ToeicTest test) {
        if (test == null) {
            return null;
        }

        Long createdById = null;
        String createdByName = null;
        if (test.getCreatedBy() != null) {
            createdById = test.getCreatedBy().getId();
            if (test.getCreatedBy().getUserProfile() != null) {
                createdByName = test.getCreatedBy().getUserProfile().getFullName();
            }
        }

        Long approvedById = null;
        String approvedByName = null;
        if (test.getApprovedBy() != null) {
            approvedById = test.getApprovedBy().getId();
            if (test.getApprovedBy().getUserProfile() != null) {
                approvedByName = test.getApprovedBy().getUserProfile().getFullName();
            }
        }

        int assignedCount = test.getTestQuestions() != null ? test.getTestQuestions().size() : 0;

        return ToeicTestResponse.builder()
                .id(test.getId())
                .testCode(test.getTestCode())
                .title(test.getTitle())
                .titleVi(test.getTitleVi())
                .testType(test.getTestType())
                .targetPart(test.getTargetPart())
                .totalQuestions(test.getTotalQuestions())
                .durationMinutes(test.getDurationMinutes())
                .targetScore(test.getTargetScore())
                .status(test.getStatus())
                .createdById(createdById)
                .createdByName(createdByName)
                .approvedById(approvedById)
                .approvedByName(approvedByName)
                .rejectionReason(test.getRejectionReason())
                .series(test.getSeries())
                .testNumber(test.getTestNumber())
                .audioFullUrl(test.getAudioFullUrl())
                .createdAt(test.getCreatedAt())
                .updatedAt(test.getUpdatedAt())
                .approvedAt(test.getApprovedAt())
                .assignedQuestionsCount(assignedCount)
                .build();
    }

    public TestQuestionItemResponse toTestQuestionItemResponse(TestQuestion tq) {
        if (tq == null) {
            return null;
        }

        QuestionResponse qr = toQuestionResponse(tq.getQuestion());
        QuestionPassageResponse pr = null;
        if (tq.getQuestion() != null && tq.getQuestion().getPassage() != null) {
            pr = toPassageResponse(tq.getQuestion().getPassage());
        }

        return TestQuestionItemResponse.builder()
                .id(tq.getId())
                .displayOrder(tq.getDisplayOrder())
                .section(tq.getSection())
                .question(qr)
                .passage(pr)
                .build();
    }

    public ToeicTestDetailResponse toTestDetailResponse(ToeicTest test, List<TestQuestion> testQuestions) {
        if (test == null) {
            return null;
        }

        List<TestQuestionItemResponse> items = (testQuestions != null ? testQuestions : Collections.<TestQuestion>emptyList())
                .stream()
                .map(this::toTestQuestionItemResponse)
                .collect(Collectors.toList());

        return ToeicTestDetailResponse.builder()
                .test(toTestResponse(test))
                .questions(items)
                .build();
    }

    public QuestionImportBatchResponse toImportBatchResponse(QuestionImportBatch batch) {
        if (batch == null) {
            return null;
        }

        String importedByName = null;
        if (batch.getImportedBy() != null && batch.getImportedBy().getUserProfile() != null) {
            importedByName = batch.getImportedBy().getUserProfile().getFullName();
        }

        return QuestionImportBatchResponse.builder()
                .id(batch.getId())
                .batchCode(batch.getBatchCode())
                .fileName(batch.getFileName())
                .sourceType(batch.getSourceType())
                .series(batch.getSeries())
                .testNumber(batch.getTestNumber())
                .totalRows(batch.getTotalRows())
                .successfulRows(batch.getSuccessfulRows())
                .failedRows(batch.getFailedRows())
                .errorLog(batch.getErrorLog())
                .importedByName(importedByName)
                .importedAt(batch.getImportedAt())
                .build();
    }
}
