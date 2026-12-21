package com.phungvanlong.trektoeic.question.mapper;

import com.phungvanlong.trektoeic.question.dto.response.QuestionImportBatchResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import com.phungvanlong.trektoeic.question.dto.response.TestQuestionItemResponse;
import com.phungvanlong.trektoeic.question.dto.response.TestSeriesResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionImportBatch;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.TestSeries;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface QuestionMapper {

    @Mapping(target = "createdById", source = "createdBy.id")
    @Mapping(target = "createdByName", source = "createdBy.userProfile.fullName")
    @Mapping(target = "imageUrls", expression = "java(passage.getImageUrls() != null ? new java.util.ArrayList<>(passage.getImageUrls()) : java.util.Collections.emptyList())")
    @Mapping(target = "questionCount", expression = "java(passage.getQuestions() != null ? passage.getQuestions().size() : 0)")
    QuestionPassageResponse toPassageResponse(QuestionPassage passage);

    @Mapping(target = "createdById", source = "passage.createdBy.id")
    @Mapping(target = "createdByName", source = "passage.createdBy.userProfile.fullName")
    @Mapping(target = "imageUrls", expression = "java(passage.getImageUrls() != null ? new java.util.ArrayList<>(passage.getImageUrls()) : java.util.Collections.emptyList())")
    @Mapping(target = "questionCount", expression = "java(questions != null ? questions.size() : 0)")
    @Mapping(target = "questions", source = "questions")
    QuestionPassageDetailResponse toPassageDetailResponse(QuestionPassage passage, List<Question> questions);

    @Mapping(target = "passageId", source = "passage.id")
    @Mapping(target = "createdById", source = "createdBy.id")
    @Mapping(target = "createdByName", source = "createdBy.userProfile.fullName")
    QuestionResponse toQuestionResponse(Question question);

    @Mapping(target = "createdById", source = "createdBy.id")
    @Mapping(target = "createdByName", source = "createdBy.userProfile.fullName")
    @Mapping(target = "approvedById", source = "approvedBy.id")
    @Mapping(target = "approvedByName", source = "approvedBy.userProfile.fullName")
    @Mapping(target = "seriesId", source = "testSeries.id")
    @Mapping(target = "seriesImageUrl", source = "testSeries.imageUrl")
    @Mapping(target = "imageUrl", expression = "java(test.getEffectiveImageUrl())")
    @Mapping(target = "audioFullUrl", expression = "java(test.getAudioFullUrl())")
    @Mapping(target = "assignedQuestionsCount", expression = "java(test.getTestQuestions() != null ? test.getTestQuestions().size() : 0)")
    ToeicTestResponse toTestResponse(ToeicTest test);

    @Mapping(target = "question", source = "question")
    @Mapping(target = "passage", source = "question.passage")
    TestQuestionItemResponse toTestQuestionItemResponse(TestQuestion tq);

    @Mapping(target = "test", source = "test")
    @Mapping(target = "questions", source = "testQuestions")
    ToeicTestDetailResponse toTestDetailResponse(ToeicTest test, List<TestQuestion> testQuestions);

    @Mapping(target = "importedByName", source = "importedBy.userProfile.fullName")
    QuestionImportBatchResponse toImportBatchResponse(QuestionImportBatch batch);

    @Mapping(target = "totalTests", expression = "java(series.getTests() != null ? series.getTests().size() : 0)")
    @Mapping(target = "publishedTests", expression = "java(countPublishedTests(series))")
    @Mapping(target = "totalQuestions", expression = "java(countSeriesQuestions(series))")
    TestSeriesResponse toSeriesResponse(TestSeries series);

    default int countPublishedTests(TestSeries series) {
        if (series.getTests() == null) return 0;
        return (int) series.getTests().stream().filter(test -> !test.isDeleted())
                .filter(test -> test.getStatus() == TestStatus.PUBLISHED).count();
    }

    default int countSeriesQuestions(TestSeries series) {
        if (series.getTests() == null) return 0;
        return series.getTests().stream().filter(test -> !test.isDeleted())
                .mapToInt(test -> test.getTotalQuestions() != null ? test.getTotalQuestions() : 200).sum();
    }
}
