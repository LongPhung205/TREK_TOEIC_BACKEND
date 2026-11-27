package com.phungvanlong.trektoeic.ai.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.phungvanlong.trektoeic.ai.generation.AnswerExplanation;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerExplanationResponse {
    private Integer questionNumber;
    private String correctAnswer;
    private ExplanationDetail correctExplanation;
    private List<OptionAnalysis> optionAnalysis;
    private String sourceLimitations;

    public static AnswerExplanationResponse from(AnswerExplanation explanation) {
        if (explanation == null) return null;
        var correct = explanation.correctExplanation();
        var correctDetail = new ExplanationDetail(correct.text(), correct.translation(), mapEvidence(correct.evidence()));
        var options = explanation.optionAnalysis().stream().map(option -> new OptionAnalysis(
                option.option(), option.optionText(), option.isCorrect(), option.errorType(), option.explanation(),
                option.translation(), mapEvidence(option.evidence()))).toList();
        return new AnswerExplanationResponse(explanation.questionNumber(), explanation.correctAnswer(),
                correctDetail, options, explanation.sourceLimitations());
    }

    private static List<Evidence> mapEvidence(List<AnswerExplanation.Evidence> evidence) {
        return evidence.stream().map(item -> new Evidence(item.chunkId(), item.quote())).toList();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExplanationDetail {
        private String text;
        private String translation;
        private List<Evidence> evidence;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OptionAnalysis {
        private String option;
        private String optionText;
        @JsonProperty("isCorrect")
        private Boolean isCorrect;
        private String errorType;
        private String explanation;
        private String translation;
        private List<Evidence> evidence;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Evidence {
        private long chunkId;
        private String quote;
    }
}
