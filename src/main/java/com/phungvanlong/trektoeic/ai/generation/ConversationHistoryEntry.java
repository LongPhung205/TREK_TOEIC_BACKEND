package com.phungvanlong.trektoeic.ai.generation;

/** Structured prior turn passed to the language model. */
public record ConversationHistoryEntry(String question, String answer, long position, String intent,
                                       QuestionReference questionReference) {
    public record QuestionReference(String exam, String seriesCode, Integer year, Integer testNumber,
                                    Integer partNumber, Integer questionNumber) {}
}
