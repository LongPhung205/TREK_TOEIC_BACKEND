package com.phungvanlong.trektoeic.ai.generation;

import com.phungvanlong.trektoeic.ai.orchestration.ConversationIntent;

public enum ResponseMode {
    ANSWER_ONLY,
    DIRECT,
    TRANSLATION,
    CLASSIFICATION,
    COMPARISON,
    EXPLANATION,
    GENERAL_CHAT;

    static ResponseMode forIntent(boolean answerOnly, ConversationIntent intent) {
        if (answerOnly) return ANSWER_ONLY;
        if (intent == null) return EXPLANATION;
        return switch (intent) {
            case ANSWER_LOOKUP -> DIRECT;
            case OPTION_TRANSLATION, QUESTION_TRANSLATION -> TRANSLATION;
            case QUESTION_CLASSIFICATION -> CLASSIFICATION;
            case OPTION_COMPARISON, QUESTION_COMPARISON -> COMPARISON;
            case ANSWER_EXPLANATION, OPTION_EXPLANATION, GRAMMAR_EXPLANATION,
                    VOCABULARY_EXPLANATION -> EXPLANATION;
            default -> EXPLANATION;
        };
    }
}
