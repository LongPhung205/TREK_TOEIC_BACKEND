package com.phungvanlong.trektoeic.ai.generation;

import java.util.List;

public record AnswerExplanation(
        Integer questionNumber,
        String correctAnswer,
        ExplanationDetail correctExplanation,
        List<OptionAnalysis> optionAnalysis,
        String sourceLimitations) {

    public record Evidence(long chunkId, String quote) {}

    public record ExplanationDetail(String text, String translation, List<Evidence> evidence) {}

    public record OptionAnalysis(String option, String optionText, boolean isCorrect, String errorType,
                                 String explanation, String translation, List<Evidence> evidence) {}
}
