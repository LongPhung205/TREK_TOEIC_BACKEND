package com.phungvanlong.trektoeic.ai.infrastructure.vectorstore;

import java.util.Locale;
import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts only metadata supported by the indexed source name, category, or chunk text. */
final class SourceMetadataResolver {
    private static final Pattern YEAR = Pattern.compile("\\b(20\\d{2})\\b");
    private static final Pattern TEST = Pattern.compile("(?i)\\btest\\s*[-_#]?\\s*(\\d+)\\b");
    private static final Pattern PART = Pattern.compile("(?i)\\bpart\\s*[-_#]?\\s*(\\d+)\\b");
    private static final Pattern QUESTION = Pattern.compile("(?i)\\b(?:question|q|cau)\\s*[-_#]?\\s*(\\d+)\\b");
    private static final Pattern OPTION = Pattern.compile("(?i)\\([A-D]\\)");
    private static final Pattern ANSWER_KEY = Pattern.compile(
            "(?i)\\b(?:answer\\s*key|correct\\s*answer|answer|dap\\s*an(?:\\s*dung)?)\\s*[:#-]");

    private SourceMetadataResolver() {}

    static VectorStore.Source resolve(long chunkId, String document, Integer page, String category, String text) {
        String searchable = normalize((document == null ? "" : document) + " " + (text == null ? "" : text));
        String normalized = searchable.toLowerCase(Locale.ROOT);
        String exam = normalized.contains("hacker") ? "HACKER"
                : normalized.contains("ets") ? "ETS" : null;
        Integer year = first(YEAR, searchable);
        Integer testNumber = first(TEST, searchable);
        Integer partNumber = first(PART, searchable);
        Integer questionNumber = first(QUESTION, normalize(text == null ? "" : text));
        String chunkType = classify(category, text);
        return new VectorStore.Source(chunkId, document, page, category, exam, year, testNumber,
                partNumber, questionNumber, chunkType);
    }

    private static Integer first(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : null;
    }

    private static String classify(String category, String text) {
        String content = text == null ? "" : text;
        String normalized = normalize(content).toLowerCase(Locale.ROOT);
        String label = normalize(category == null ? "" : category).toLowerCase(Locale.ROOT);
        if (normalized.contains("[transcript]") || normalized.contains("transcript:")
                || label.contains("transcript")) return "TRANSCRIPT";
        if (label.contains("vocab") || normalized.startsWith("vocabulary") || normalized.startsWith("từ vựng")) {
            return "VOCABULARY";
        }
        if (label.contains("grammar") || normalized.startsWith("grammar") || normalized.startsWith("ngữ pháp")) {
            return "GRAMMAR";
        }
        boolean answerKey = ANSWER_KEY.matcher(normalized).find();
        long optionCount = OPTION.matcher(normalized).results().count();
        if (answerKey && optionCount >= 3) return "ANSWER_KEY_AND_OPTIONS";
        if (answerKey) return "ANSWER_KEY";
        if (optionCount >= 3) return "ANSWER_OPTIONS";
        if (normalized.contains("[passage]") || normalized.startsWith("passage:")) return "PASSAGE";
        if (normalized.contains("[question]") || normalized.startsWith("question:")) return "QUESTION";
        return null;
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D');
    }
}
