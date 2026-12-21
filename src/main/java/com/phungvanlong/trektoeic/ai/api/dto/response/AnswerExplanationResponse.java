package com.phungvanlong.trektoeic.ai.api.dto.response;

import lombok.*;
import java.util.List;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.ai.generation.AnswerExplanation;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerExplanationResponse {
    private Integer questionNumber;
    private String correctAnswer;
    private String answerStatus;
    private ExplanationDetail correctExplanation;
    private List<OptionAnalysis> optionAnalysis;
    private TeachingContent teachingContent;
    private String questionType;
    private String questionTypeLabel;
    private Comparison comparison;
    private List<SourceLimitation> sourceLimitations;
    private List<QuestionTypeResult> questionClassifications;

    public static AnswerExplanationResponse from(AnswerExplanation explanation) {
        if (explanation == null) return null;
        var correct = explanation.correctExplanation();
        var correctDetail = correct == null ? null
                : new ExplanationDetail(correct.text(), correct.translation(), mapEvidence(correct.evidence()));
        var options = explanation.optionAnalysis() == null ? List.<OptionAnalysis>of()
                : explanation.optionAnalysis().stream().filter(Objects::nonNull).map(option ->
                    new OptionAnalysis(option.option(), option.optionText(), option.translation(), option.keyStatus(),
                            option.verificationStatus(), option.isCorrect(), option.errorType(), option.explanation(),
                            option.languageAnalysis() == null ? null : new LanguageAnalysis(
                                    option.languageAnalysis().actionMeaning(),
                                    mapLanguageItems(option.languageAnalysis().vocabulary()),
                                    mapLanguageItems(option.languageAnalysis().grammar())),
                            option.comparisonWithCorrectAnswer() == null ? null
                                    : new ComparisonWithCorrectAnswer(
                                            option.comparisonWithCorrectAnswer().correctOption(),
                                            option.comparisonWithCorrectAnswer().correctOptionText(),
                                            option.comparisonWithCorrectAnswer().difference(),
                                            option.comparisonWithCorrectAnswer().reasonNotCorrect()),
                            mapEvidence(option.evidence()))).toList();
        var teaching = explanation.teachingContent() == null ? null : new TeachingContent(
                mapItems(explanation.teachingContent().vocabulary()), mapItems(explanation.teachingContent().grammar()),
                explanation.teachingContent().learningStrategy(), explanation.teachingContent().examTip(),
                explanation.teachingContent().takeaway());
        var comparison = explanation.comparison() == null ? null : new Comparison(
                explanation.comparison().questions() == null ? List.of()
                        : explanation.comparison().questions().stream().map(question -> new QuestionComparison(
                                question.questionNumber(), question.questionType(), question.description())).toList(),
                explanation.comparison().summary());
        var limitations = explanation.sourceLimitations() == null ? List.<SourceLimitation>of()
                : explanation.sourceLimitations().stream().map(item -> new SourceLimitation(item.type(), item.message()))
                        .toList();
        var classifications = explanation.questionClassifications() == null ? List.<QuestionTypeResult>of()
                : explanation.questionClassifications().stream().map(item -> new QuestionTypeResult(
                        item.questionNumber(), item.questionType(), item.questionTypeLabel(),
                        mapEvidence(item.evidence()))).toList();
        return new AnswerExplanationResponse(explanation.questionNumber(), explanation.correctAnswer(),
                explanation.answerStatus(), correctDetail, options, teaching, explanation.questionType(),
                explanation.questionTypeLabel(), comparison, limitations, classifications);
    }

    private static List<TeachingItem> mapItems(List<AnswerExplanation.TeachingItem> items) {
        return items == null ? List.of() : items.stream().map(item -> new TeachingItem(
                item.term(), item.meaning(), item.example(), item.explanation())).toList();
    }

    private static List<LanguageItem> mapLanguageItems(List<AnswerExplanation.LanguageItem> items) {
        return items == null ? List.of() : items.stream().map(item -> new LanguageItem(
                item.term(), item.meaning(), item.explanation())).toList();
    }

    private static List<Evidence> mapEvidence(List<AnswerExplanation.Evidence> evidence) {
        return evidence == null ? List.of()
                : evidence.stream().map(item -> new Evidence(item.chunkId(), item.quote())).toList();
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ExplanationDetail {
        private String text;
        private String translation;
        private List<Evidence> evidence;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class OptionAnalysis {
        private String option;
        private String optionText;
        private String translation;
        private String keyStatus;
        private String verificationStatus;
        private Boolean isCorrect;
        private String errorType;
        private String explanation;
        private LanguageAnalysis languageAnalysis;
        private ComparisonWithCorrectAnswer comparisonWithCorrectAnswer;
        private List<Evidence> evidence;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class LanguageAnalysis {
        private String actionMeaning;
        private List<LanguageItem> vocabulary;
        private List<LanguageItem> grammar;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class LanguageItem {
        private String term;
        private String meaning;
        private String explanation;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ComparisonWithCorrectAnswer {
        private String correctOption;
        private String correctOptionText;
        private String difference;
        private String reasonNotCorrect;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class TeachingContent {
        private List<TeachingItem> vocabulary;
        private List<TeachingItem> grammar;
        private List<String> learningStrategy;
        private String examTip;
        private String takeaway;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class TeachingItem {
        private String term;
        private String meaning;
        private String example;
        private String explanation;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class SourceLimitation {
        private String type;
        private String message;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class Comparison {
        private List<QuestionComparison> questions;
        private String summary;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class QuestionComparison {
        private Integer questionNumber;
        private String questionType;
        private String description;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class QuestionTypeResult {
        private Integer questionNumber;
        private String questionType;
        private String questionTypeLabel;
        private List<Evidence> evidence;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class Evidence {
        private long chunkId;
        private String quote;
    }
}
