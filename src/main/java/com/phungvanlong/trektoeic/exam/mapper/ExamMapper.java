package com.phungvanlong.trektoeic.exam.mapper;

import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptProgressResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptResultResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptReviewResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.exam.dto.response.DiagnosticGroupDto;
import com.phungvanlong.trektoeic.exam.dto.response.ExamQuestionItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.MyAttemptItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.PartDiagnosticDto;
import com.phungvanlong.trektoeic.exam.dto.response.PartStatDto;
import com.phungvanlong.trektoeic.exam.dto.response.QuestionReviewItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.ScoreTrendPointResponse;
import com.phungvanlong.trektoeic.exam.dto.response.StudentExamTestItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.StudentResultsSummaryResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.exam.dto.request.StudentAnswerDto;
import com.phungvanlong.trektoeic.exam.entity.ExamAnswer;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.ArrayList;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ExamMapper {

    @Mapping(target = "seriesId", source = "test.testSeries.id")
    @Mapping(target = "totalCompletedAttempts", source = "completedCount")
    @Mapping(target = "hasCompletedByMe", source = "hasCompleted")
    @Mapping(target = "hasInProgressByMe", expression = "java(inProgressAttemptId != null)")
    StudentExamTestItemResponse toStudentExamTestItem(ToeicTest test, long completedCount,
                                                      boolean hasCompleted, Long inProgressAttemptId);

    @Mapping(target = "attemptId", source = "attempt.id")
    @Mapping(target = "testId", source = "attempt.test.id")
    @Mapping(target = "testCode", source = "attempt.test.testCode")
    @Mapping(target = "testTitle", source = "title")
    @Mapping(target = "durationSeconds", source = "durationSeconds")
    @Mapping(target = "remainingSeconds", source = "remainingSeconds")
    @Mapping(target = "totalQuestions", expression = "java(questions != null ? questions.size() : 0)")
    AttemptStartResponse toAttemptStartResponse(ExamAttempt attempt, String title, int durationSeconds,
                                                int remainingSeconds, List<ExamQuestionItemResponse> questions);

    @Mapping(target = "attemptId", source = "attempt.id")
    @Mapping(target = "testId", source = "attempt.test.id")
    @Mapping(target = "testCode", source = "attempt.test.testCode")
    @Mapping(target = "testTitle", source = "attempt.test.title")
    AttemptProgressResponse toAttemptProgressResponse(ExamAttempt attempt, int remainingSeconds,
                                                      List<StudentAnswerDto> answers,
                                                      List<ExamQuestionItemResponse> questions);

    PartStatDto toPartStat(short partNumber, String partName, String section, int totalQuestions,
                           int correctCount, int wrongCount, int unattemptedCount, double accuracyPercentage);

    @Mapping(target = "attemptId", source = "attempt.id")
    @Mapping(target = "testId", source = "attempt.test.id")
    @Mapping(target = "testCode", source = "attempt.test.testCode")
    @Mapping(target = "testTitle", source = "attempt.test.title")
    @Mapping(target = "timeSpentSeconds", expression = "java(attempt.getTimeSpentSeconds() != null ? attempt.getTimeSpentSeconds() : 0)")
    @Mapping(target = "listeningCorrect", expression = "java(attempt.getListeningCorrect() != null ? attempt.getListeningCorrect() : 0)")
    @Mapping(target = "readingCorrect", expression = "java(attempt.getReadingCorrect() != null ? attempt.getReadingCorrect() : 0)")
    @Mapping(target = "listeningScore", expression = "java(attempt.getListeningScore() != null ? attempt.getListeningScore() : 5)")
    @Mapping(target = "readingScore", expression = "java(attempt.getReadingScore() != null ? attempt.getReadingScore() : 5)")
    @Mapping(target = "totalScore", expression = "java(attempt.getTotalScore() != null ? attempt.getTotalScore() : 10)")
    AttemptResultResponse toAttemptResultResponse(ExamAttempt attempt, int totalQuestions, int totalCorrect,
                                                  double overallAccuracyPercentage, List<PartStatDto> partStats);

    @Mapping(target = "totalQuestions", constant = "0")
    @Mapping(target = "answeredCount", constant = "0")
    @Mapping(target = "correctCount", constant = "0")
    @Mapping(target = "wrongCount", constant = "0")
    @Mapping(target = "unattemptedCount", constant = "0")
    @Mapping(target = "wrongRate", constant = "0.0")
    @Mapping(target = "accuracyPercentage", constant = "0.0")
    PartDiagnosticDto newPartDiagnostic(String partName, short partNumber, String section);

    @Mapping(target = "totalCount", constant = "0")
    @Mapping(target = "answeredCount", constant = "0")
    @Mapping(target = "wrongCount", constant = "0")
    @Mapping(target = "unattemptedCount", constant = "0")
    @Mapping(target = "wrongRate", constant = "0.0")
    DiagnosticGroupDto newDiagnosticGroup(short partNumber, String questionType, String topicTag, String label);

    AttemptDiagnosticResponse toAttemptDiagnosticResponse(Long attemptId, List<PartDiagnosticDto> parts,
                                                          List<DiagnosticGroupDto> wrongGroups,
                                                          List<DiagnosticGroupDto> questionTypeGroups);
    StudentResultsSummaryResponse toStudentResultsSummary(long totalAttempts, Integer highestScore,
                                                          Integer latestScore, Integer listeningScore,
                                                          Integer readingScore, Integer improvement,
                                                          List<ScoreTrendPointResponse> scoreTrend);

    @Mapping(target = "questionId", source = "question.id")
    @Mapping(target = "displayOrder", source = "displayOrder")
    @Mapping(target = "section", source = "section")
    @Mapping(target = "passageId", source = "question.passage.id")
    @Mapping(target = "passageCode", source = "question.passage.passageCode")
    @Mapping(target = "passageTitle", source = "question.passage.passageTitle")
    @Mapping(target = "passageText", source = "question.passage.passageText")
    @Mapping(target = "passageAudioUrl", source = "question.passage.audioUrl")
    @Mapping(target = "passageImageUrls", source = "question.passage.imageUrls")
    @Mapping(target = "passageType", source = "question.passage.passageType")
    ExamQuestionItemResponse mapExamQuestionItem(Question question, int displayOrder, String section);

    default ExamQuestionItemResponse toExamQuestionItem(TestQuestion testQuestion) {
        return testQuestion == null || testQuestion.getQuestion() == null ? null
                : mapExamQuestionItem(testQuestion.getQuestion(), testQuestion.getDisplayOrder(), testQuestion.getSection());
    }
    default ExamQuestionItemResponse toExamQuestionItem(Question question, int displayOrder) {
        return question == null ? null : mapExamQuestionItem(question, displayOrder,
                question.getPartNumber() <= 4 ? "LISTENING" : "READING");
    }
    default List<ExamQuestionItemResponse> toExamQuestionItems(List<Question> questions) {
        List<ExamQuestionItemResponse> responses = new ArrayList<>(questions.size());
        for (int index = 0; index < questions.size(); index++) responses.add(toExamQuestionItem(questions.get(index), index + 1));
        return responses;
    }

    @Mapping(target = "questionId", source = "answer.question.id")
    @Mapping(target = "displayOrder", source = "displayOrder")
    @Mapping(target = "section", expression = "java(answer.getQuestion().getPartNumber() <= 4 ? \"LISTENING\" : \"READING\")")
    @Mapping(target = "partNumber", source = "answer.question.partNumber")
    @Mapping(target = "questionNumberInPart", source = "answer.question.questionNumberInPart")
    @Mapping(target = "questionText", source = "answer.question.questionText")
    @Mapping(target = "audioUrl", source = "answer.question.audioUrl")
    @Mapping(target = "imageUrl", source = "answer.question.imageUrl")
    @Mapping(target = "optionA", source = "answer.question.optionA")
    @Mapping(target = "optionB", source = "answer.question.optionB")
    @Mapping(target = "optionC", source = "answer.question.optionC")
    @Mapping(target = "optionD", source = "answer.question.optionD")
    @Mapping(target = "correctOption", source = "answer.question.correctOption")
    @Mapping(target = "explanation", source = "answer.question.explanation")
    @Mapping(target = "transcript", source = "answer.question.transcript")
    @Mapping(target = "questionType", source = "answer.question.questionType")
    @Mapping(target = "topicTag", source = "answer.question.topicTag")
    @Mapping(target = "passageId", source = "answer.question.passage.id")
    @Mapping(target = "passageCode", source = "answer.question.passage.passageCode")
    @Mapping(target = "passageTitle", source = "answer.question.passage.passageTitle")
    @Mapping(target = "passageText", source = "answer.question.passage.passageText")
    @Mapping(target = "passageAudioUrl", source = "answer.question.passage.audioUrl")
    @Mapping(target = "passageImageUrls", source = "answer.question.passage.imageUrls")
    @Mapping(target = "passageType", source = "answer.question.passage.passageType")
    QuestionReviewItemResponse toQuestionReviewItem(ExamAnswer answer, int displayOrder);

    @Mapping(target = "attemptId", source = "attempt.id")
    @Mapping(target = "testId", source = "attempt.test.id")
    @Mapping(target = "testCode", source = "attempt.test.testCode")
    @Mapping(target = "testTitle", source = "attempt.test.title")
    AttemptReviewResponse toAttemptReviewResponse(ExamAttempt attempt, List<QuestionReviewItemResponse> questions);

    @Mapping(target = "attemptId", source = "attempt.id")
    @Mapping(target = "testId", source = "attempt.test.id")
    @Mapping(target = "testCode", source = "attempt.test.testCode")
    @Mapping(target = "testTitle", source = "attempt.test.title")
    @Mapping(target = "series", source = "attempt.test.series")
    @Mapping(target = "testType", source = "attempt.test.testType")
    @Mapping(target = "totalQuestions", expression = "java(attempt.getAnswers() != null ? attempt.getAnswers().size() : 200)")
    @Mapping(target = "totalCorrect", expression = "java((attempt.getListeningCorrect() != null ? attempt.getListeningCorrect() : 0) + (attempt.getReadingCorrect() != null ? attempt.getReadingCorrect() : 0))")
    MyAttemptItemResponse toMyAttemptItem(ExamAttempt attempt);

    @Mapping(target = "testTitle", source = "test.title")
    @Mapping(target = "totalCorrect", expression = "java((attempt.getListeningCorrect() != null ? attempt.getListeningCorrect() : 0) + (attempt.getReadingCorrect() != null ? attempt.getReadingCorrect() : 0))")
    @Mapping(target = "totalQuestions", expression = "java(attempt.getAnswers() != null ? attempt.getAnswers().size() : 200)")
    ScoreTrendPointResponse toScoreTrendPoint(ExamAttempt attempt);
}
