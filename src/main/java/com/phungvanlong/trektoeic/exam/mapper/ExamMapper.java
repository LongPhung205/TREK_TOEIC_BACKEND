package com.phungvanlong.trektoeic.exam.mapper;

import com.phungvanlong.trektoeic.exam.dto.request.StudentAnswerDto;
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
import com.phungvanlong.trektoeic.exam.entity.ExamAnswer;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Maps exam domain entities to API response DTOs.
 */
@Component
public class ExamMapper {

    public StudentExamTestItemResponse toStudentExamTestItem(
        ToeicTest test,
        long completedCount,
        boolean hasCompleted,
        Long inProgressAttemptId) {
        if (test == null) {
            return null;
        }

        return StudentExamTestItemResponse.builder()
            .id(test.getId())
            .testCode(test.getTestCode())
            .title(test.getTitle())
            .titleVi(test.getTitleVi())
            .testType(test.getTestType())
            .targetPart(test.getTargetPart())
            .totalQuestions(test.getTotalQuestions())
            .durationMinutes(test.getDurationMinutes())
            .targetScore(test.getTargetScore())
            .series(test.getSeries())
            .seriesId(test.getTestSeries() != null ? test.getTestSeries().getId() : null)
            .imageUrl(test.getImageUrl())
            .testNumber(test.getTestNumber())
            .totalCompletedAttempts(completedCount)
            .hasCompletedByMe(hasCompleted)
            .hasInProgressByMe(inProgressAttemptId != null)
            .inProgressAttemptId(inProgressAttemptId)
            .createdAt(test.getCreatedAt())
            .build();
    }

    public AttemptStartResponse toAttemptStartResponse(
        ExamAttempt attempt,
        String title,
        int durationSeconds,
        int remainingSeconds,
        List<ExamQuestionItemResponse> questions) {
        if (attempt == null) {
            return null;
        }
        return AttemptStartResponse.builder()
            .attemptId(attempt.getId())
            .testId(attempt.getTest().getId())
            .testCode(attempt.getTest().getTestCode())
            .testTitle(title)
            .mode(attempt.getMode())
            .durationSeconds(durationSeconds)
            .remainingSeconds(remainingSeconds)
            .startedAt(attempt.getStartedAt())
            .totalQuestions(questions.size())
            .questions(questions)
            .build();
    }

    public AttemptProgressResponse toAttemptProgressResponse(
        ExamAttempt attempt,
        int remainingSeconds,
        List<StudentAnswerDto> answers,
        List<ExamQuestionItemResponse> questions) {
        if (attempt == null) {
            return null;
        }
        return AttemptProgressResponse.builder()
            .attemptId(attempt.getId())
            .testId(attempt.getTest().getId())
            .testCode(attempt.getTest().getTestCode())
            .testTitle(attempt.getTest().getTitle())
            .mode(attempt.getMode())
            .remainingSeconds(remainingSeconds)
            .startedAt(attempt.getStartedAt())
            .answers(answers)
            .questions(questions)
            .build();
    }

    public PartStatDto toPartStat(
        short partNumber,
        String partName,
        String section,
        int totalQuestions,
        int correctCount,
        int wrongCount,
        int unattemptedCount,
        double accuracyPercentage) {
        return PartStatDto.builder()
            .partNumber(partNumber)
            .partName(partName)
            .section(section)
            .totalQuestions(totalQuestions)
            .correctCount(correctCount)
            .wrongCount(wrongCount)
            .unattemptedCount(unattemptedCount)
            .accuracyPercentage(accuracyPercentage)
            .build();
    }

    public AttemptResultResponse toAttemptResultResponse(
        ExamAttempt attempt,
        int totalQuestions,
        int totalCorrect,
        double overallAccuracyPercentage,
        List<PartStatDto> partStats) {
        if (attempt == null) {
            return null;
        }
        return AttemptResultResponse.builder()
            .attemptId(attempt.getId())
            .testId(attempt.getTest().getId())
            .testCode(attempt.getTest().getTestCode())
            .testTitle(attempt.getTest().getTitle())
            .mode(attempt.getMode())
            .status(attempt.getStatus())
            .startedAt(attempt.getStartedAt())
            .submittedAt(attempt.getSubmittedAt())
            .timeSpentSeconds(attempt.getTimeSpentSeconds() != null ? attempt.getTimeSpentSeconds() : 0)
            .totalQuestions(totalQuestions)
            .totalCorrect(totalCorrect)
            .listeningCorrect(attempt.getListeningCorrect() != null ? attempt.getListeningCorrect() : 0)
            .readingCorrect(attempt.getReadingCorrect() != null ? attempt.getReadingCorrect() : 0)
            .listeningScore(attempt.getListeningScore() != null ? attempt.getListeningScore() : 5)
            .readingScore(attempt.getReadingScore() != null ? attempt.getReadingScore() : 5)
            .totalScore(attempt.getTotalScore() != null ? attempt.getTotalScore() : 10)
            .overallAccuracyPercentage(overallAccuracyPercentage)
            .partStats(partStats)
            .build();
    }

    public PartDiagnosticDto newPartDiagnostic(String partName, short partNumber, String section) {
        return PartDiagnosticDto.builder()
            .partNumber(partNumber)
            .partName(partName)
            .section(section)
            .totalQuestions(0)
            .answeredCount(0)
            .correctCount(0)
            .wrongCount(0)
            .unattemptedCount(0)
            .wrongRate(0.0)
            .accuracyPercentage(0.0)
            .build();
    }

    public DiagnosticGroupDto newDiagnosticGroup(
        short partNumber, String questionType, String topicTag, String label) {
        return DiagnosticGroupDto.builder()
            .partNumber(partNumber)
            .questionType(questionType)
            .topicTag(topicTag)
            .label(label)
            .totalCount(0)
            .answeredCount(0)
            .wrongCount(0)
            .unattemptedCount(0)
            .wrongRate(0.0)
            .build();
    }

    public AttemptDiagnosticResponse toAttemptDiagnosticResponse(
        Long attemptId,
        List<PartDiagnosticDto> parts,
        List<DiagnosticGroupDto> wrongGroups,
        List<DiagnosticGroupDto> questionTypeGroups) {
        return AttemptDiagnosticResponse.builder()
            .attemptId(attemptId)
            .parts(parts)
            .wrongGroups(wrongGroups)
            .questionTypeGroups(questionTypeGroups)
            .build();
    }

    public StudentResultsSummaryResponse toStudentResultsSummary(
        long totalAttempts,
        Integer highestScore,
        Integer latestScore,
        Integer listeningScore,
        Integer readingScore,
        Integer improvement,
        List<ScoreTrendPointResponse> scoreTrend) {
        return StudentResultsSummaryResponse.builder()
            .totalAttempts(totalAttempts)
            .highestScore(highestScore)
            .latestScore(latestScore)
            .listeningScore(listeningScore)
            .readingScore(readingScore)
            .improvement(improvement)
            .scoreTrend(scoreTrend)
            .build();
    }

    public ExamQuestionItemResponse toExamQuestionItem(TestQuestion testQuestion) {
        if (testQuestion == null || testQuestion.getQuestion() == null) {
            return null;
        }

        Question question = testQuestion.getQuestion();
        return toExamQuestionItem(question, (int) testQuestion.getDisplayOrder(), testQuestion.getSection());
    }

    public ExamQuestionItemResponse toExamQuestionItem(Question question, int displayOrder) {
        if (question == null) {
            return null;
        }
        String section = question.getPartNumber() <= 4 ? "LISTENING" : "READING";
        return toExamQuestionItem(question, displayOrder, section);
    }

    public List<ExamQuestionItemResponse> toExamQuestionItems(List<Question> questions) {
        List<ExamQuestionItemResponse> responses = new ArrayList<>(questions.size());
        for (int index = 0; index < questions.size(); index++) {
            responses.add(toExamQuestionItem(questions.get(index), index + 1));
        }
        return responses;
    }

    public QuestionReviewItemResponse toQuestionReviewItem(ExamAnswer answer, int displayOrder) {
        if (answer == null || answer.getQuestion() == null) {
            return null;
        }

        Question question = answer.getQuestion();
        QuestionPassage passage = question.getPassage();
        return QuestionReviewItemResponse.builder()
            .questionId(question.getId())
            .displayOrder(displayOrder)
            .section(question.getPartNumber() <= 4 ? "LISTENING" : "READING")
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
            .selectedOption(answer.getSelectedOption())
            .isCorrect(answer.getIsCorrect())
            .isFlagged(answer.getIsFlagged())
            .explanation(question.getExplanation())
            .transcript(question.getTranscript())
            .questionType(question.getQuestionType())
            .topicTag(question.getTopicTag())
            .passageId(passage != null ? passage.getId() : null)
            .passageCode(passage != null ? passage.getPassageCode() : null)
            .passageTitle(passage != null ? passage.getPassageTitle() : null)
            .passageText(passage != null ? passage.getPassageText() : null)
            .passageAudioUrl(passage != null ? passage.getAudioUrl() : null)
            .passageImageUrls(passage != null ? passage.getImageUrls() : null)
            .passageType(passage != null ? passage.getPassageType() : null)
            .build();
    }

    public AttemptReviewResponse toAttemptReviewResponse(
        ExamAttempt attempt, List<QuestionReviewItemResponse> questions) {
        if (attempt == null) {
            return null;
        }

        return AttemptReviewResponse.builder()
            .attemptId(attempt.getId())
            .testId(attempt.getTest().getId())
            .testCode(attempt.getTest().getTestCode())
            .testTitle(attempt.getTest().getTitle())
            .mode(attempt.getMode())
            .startedAt(attempt.getStartedAt())
            .submittedAt(attempt.getSubmittedAt())
            .timeSpentSeconds(attempt.getTimeSpentSeconds())
            .listeningScore(attempt.getListeningScore())
            .readingScore(attempt.getReadingScore())
            .totalScore(attempt.getTotalScore())
            .questions(questions)
            .build();
    }

    public MyAttemptItemResponse toMyAttemptItem(ExamAttempt attempt) {
        if (attempt == null) {
            return null;
        }

        int totalQuestions = attempt.getAnswers() != null ? attempt.getAnswers().size() : 200;
        int totalCorrect = (attempt.getListeningCorrect() != null ? attempt.getListeningCorrect() : 0)
            + (attempt.getReadingCorrect() != null ? attempt.getReadingCorrect() : 0);
        return MyAttemptItemResponse.builder()
            .attemptId(attempt.getId())
            .testId(attempt.getTest().getId())
            .liveExamSessionId(attempt.getLiveExamSessionId())
            .testCode(attempt.getTest().getTestCode())
            .testTitle(attempt.getTest().getTitle())
            .series(attempt.getTest().getSeries())
            .testType(attempt.getTest().getTestType())
            .mode(attempt.getMode())
            .status(attempt.getStatus())
            .listeningScore(attempt.getListeningScore())
            .readingScore(attempt.getReadingScore())
            .totalScore(attempt.getTotalScore())
            .totalCorrect(totalCorrect)
            .totalQuestions(totalQuestions)
            .timeSpentSeconds(attempt.getTimeSpentSeconds())
            .startedAt(attempt.getStartedAt())
            .submittedAt(attempt.getSubmittedAt())
            .build();
    }

    public ScoreTrendPointResponse toScoreTrendPoint(ExamAttempt attempt) {
        if (attempt == null) {
            return null;
        }
        return ScoreTrendPointResponse.builder()
            .submittedAt(attempt.getSubmittedAt())
            .testTitle(attempt.getTest().getTitle())
            .totalScore(attempt.getTotalScore())
            .totalCorrect((attempt.getListeningCorrect() != null ? attempt.getListeningCorrect() : 0)
                + (attempt.getReadingCorrect() != null ? attempt.getReadingCorrect() : 0))
            .totalQuestions(attempt.getAnswers() != null ? attempt.getAnswers().size() : 200)
            .build();
    }

    private ExamQuestionItemResponse toExamQuestionItem(Question question, int displayOrder, String section) {
        QuestionPassage passage = question.getPassage();
        return ExamQuestionItemResponse.builder()
            .questionId(question.getId())
            .displayOrder(displayOrder)
            .section(section)
            .partNumber(question.getPartNumber())
            .questionNumberInPart(question.getQuestionNumberInPart())
            .questionText(question.getQuestionText())
            .audioUrl(question.getAudioUrl())
            .imageUrl(question.getImageUrl())
            .optionA(question.getOptionA())
            .optionB(question.getOptionB())
            .optionC(question.getOptionC())
            .optionD(question.getOptionD())
            .questionType(question.getQuestionType())
            .topicTag(question.getTopicTag())
            .passageId(passage != null ? passage.getId() : null)
            .passageCode(passage != null ? passage.getPassageCode() : null)
            .passageTitle(passage != null ? passage.getPassageTitle() : null)
            .passageText(passage != null ? passage.getPassageText() : null)
            .passageAudioUrl(passage != null ? passage.getAudioUrl() : null)
            .passageImageUrls(passage != null ? passage.getImageUrls() : null)
            .passageType(passage != null ? passage.getPassageType() : null)
            .build();
    }
}
