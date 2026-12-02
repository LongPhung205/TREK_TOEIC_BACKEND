package com.phungvanlong.trektoeic.ai.generation;

import com.fasterxml.jackson.annotation.JsonAlias;
import java.util.List;

public record AnswerExplanation(
        Integer questionNumber,
        String correctAnswer,
        String answerStatus,
        ExplanationDetail correctExplanation,
        List<OptionAnalysis> optionAnalysis,
        TeachingContent teachingContent,
        String questionType,
        String questionTypeLabel,
        Comparison comparison,
        List<SourceLimitation> sourceLimitations,
        List<QuestionTypeResult> questionClassifications) {

    public record Evidence(long chunkId, String quote) {}

    public record ExplanationDetail(String text, String translation, List<Evidence> evidence) {}

    public record OptionAnalysis(String option, @JsonAlias("text") String optionText, String translation,
                                 String keyStatus, String verificationStatus, Boolean isCorrect,
                                 String errorType, String explanation,
                                 LanguageAnalysis languageAnalysis,
                                 ComparisonWithCorrectAnswer comparisonWithCorrectAnswer,
                                 List<Evidence> evidence) {}

    public record LanguageAnalysis(String actionMeaning, List<LanguageItem> vocabulary,
                                   List<LanguageItem> grammar) {}

    public record LanguageItem(String term, String meaning, String explanation) {}

    public record ComparisonWithCorrectAnswer(String correctOption, String correctOptionText, String difference,
                                              String reasonNotCorrect) {}

    public record TeachingContent(List<TeachingItem> vocabulary, List<TeachingItem> grammar,
                                  List<String> learningStrategy, String examTip, String takeaway) {}

    public record TeachingItem(String term, String meaning, String example, String explanation) {}

    public record SourceLimitation(String type, String message) {}

    public record Comparison(List<QuestionComparison> questions, String summary) {}

    public record QuestionComparison(Integer questionNumber, String questionType, String description) {}

    public record QuestionTypeResult(Integer questionNumber, String questionType,
                                     String questionTypeLabel, List<Evidence> evidence) {}
}
