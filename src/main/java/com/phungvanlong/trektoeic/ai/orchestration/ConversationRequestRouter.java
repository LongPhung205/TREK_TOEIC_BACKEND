package com.phungvanlong.trektoeic.ai.orchestration;

import com.phungvanlong.trektoeic.ai.memory.ConversationMemoryService;
import java.text.Normalizer;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Routes clear conversational follow-ups to the last grounded context before document retrieval. */
public final class ConversationRequestRouter {
    public enum Type { CONTEXT_FOLLOW_UP, NEW_REQUEST, CLARIFY_TEST, RESOLVED_CLARIFICATION }

    public record Plan(Type type, List<String> targetOptions, int contextTurnIndex, String resolvedQuestion,
                       String missingField) {
        public Plan(Type type, List<String> targetOptions) {
            this(type, targetOptions, -1, null, null);
        }

        public Plan(Type type, List<String> targetOptions, int contextTurnIndex) {
            this(type, targetOptions, contextTurnIndex, null, null);
        }
    }

    private static final Pattern EXAM_REFERENCE = Pattern.compile(
            "(?iu)\\b(?:ets|20\\d{2}|test\\s*\\d+|part\\s*\\d+|cau\\s*\\d+|question\\s*\\d+)\\b");
    private static final Pattern ETS_YEAR = Pattern.compile("(?iu)\\bets[\\s_-]*(20\\d{2})\\b");
    private static final Pattern TEST_NUMBER = Pattern.compile("(?iu)\\btest\\s*(\\d+)\\b");
    private static final Pattern TEST_ANSWER = Pattern.compile("(?iu)\\btest\\s*(\\d+)\\b");
    private static final Pattern BARE_NUMBER_ANSWER = Pattern.compile("^\\s*(\\d+)\\s*[.!]?\\s*$");
    private static final Pattern QUESTION_NUMBER = Pattern.compile("(?iu)\\b(?:cau|question)\\s*(\\d+)\\b");
    private static final Pattern PART_NUMBER = Pattern.compile("(?iu)\\bpart\\s*(\\d+)\\b");
    private static final Pattern OPTION_ACTION = Pattern.compile(
            "(?iu)\\b([a-d])\\s+(?:lai\\s+)?(?:sai|dung|incorrect|correct)\\b|"
                    + "\\b(?:sai|dung|incorrect|correct)\\s+(?:la\\s+)?([a-d])\\b");
    private static final Pattern REFERENCED_OPTION = Pattern.compile(
            "(?iu)\\b(?:con|about|option)\\s+([a-d])\\b");
    private static final Pattern FOLLOW_UP_CUE = Pattern.compile(
            "(?iu)\\b(?:tai sao|vi sao|why|giai thich|explain|con|them|khac|dich|translate|more|elaborate)\\b");
    private static final Pattern CONTEXT_REFERENCE = Pattern.compile(
            "(?iu)\\b(?:cau nay|dap an nay|do|vay|that|this|it|above|previous|more detail|"
                    + "giai thich ky hon|explain more|translate this|dich cau nay)\\b");

    private ConversationRequestRouter() {}

    public static Plan route(String question, List<ConversationMemoryService.Turn> turns) {
        String normalized = stripAccents(question);
        if (!turns.isEmpty()) {
            var pending = turns.get(turns.size() - 1).pendingRequest();
            if (pending != null && "TEST_NUMBER".equals(pending.missingField())) {
                Matcher testAnswer = TEST_ANSWER.matcher(normalized);
                Matcher bareNumber = BARE_NUMBER_ANSWER.matcher(normalized);
                String testNumber = testAnswer.find() ? testAnswer.group(1)
                        : bareNumber.matches() ? bareNumber.group(1) : null;
                if (testNumber != null) {
                    String resolved = pending.originalQuestion().replaceFirst(
                            "(?iu)(ETS[\\s_-]*20\\d{2})", "$1 Test " + testNumber);
                    return new Plan(Type.RESOLVED_CLARIFICATION, List.of(), -1,
                            resolved, null);
                }
                return new Plan(Type.CLARIFY_TEST, List.of(), -1, pending.originalQuestion(), "TEST_NUMBER");
            }
        }
        Matcher yearMatcher = ETS_YEAR.matcher(normalized);
        Matcher questionMatcher = QUESTION_NUMBER.matcher(normalized);
        if (yearMatcher.find() && questionMatcher.find() && !TEST_NUMBER.matcher(normalized).find()) {
            String year = yearMatcher.group(1);
            String questionNumber = questionMatcher.group(1);
            Matcher partMatcher = PART_NUMBER.matcher(normalized);
            String part = partMatcher.find() ? partMatcher.group(1) : null;
            for (int i = turns.size() - 1; i >= 0; i--) {
                var turn = turns.get(i);
                if (!turn.sources().isEmpty() && matchesReference(turn.question(), year, questionNumber, part)) {
                    return new Plan(Type.CONTEXT_FOLLOW_UP, List.of(), i);
                }
            }
            return new Plan(Type.CLARIFY_TEST, List.of(), -1, question, "TEST_NUMBER");
        }
        if (turns.isEmpty() || EXAM_REFERENCE.matcher(stripAccents(question)).find()) {
            return new Plan(Type.NEW_REQUEST, List.of());
        }
        var previous = turns.get(turns.size() - 1);
        if (previous.sources().isEmpty()) return new Plan(Type.NEW_REQUEST, List.of());

        Matcher matcher = OPTION_ACTION.matcher(normalized);
        var options = new java.util.LinkedHashSet<String>();
        while (matcher.find()) {
            options.add((matcher.group(1) != null ? matcher.group(1) : matcher.group(2)).toUpperCase());
        }
        Matcher referencedOption = REFERENCED_OPTION.matcher(normalized);
        while (referencedOption.find()) options.add(referencedOption.group(1).toUpperCase());
        boolean conversational = FOLLOW_UP_CUE.matcher(normalized).find();
        boolean refersToPriorTurn = CONTEXT_REFERENCE.matcher(normalized).find()
                || (normalized.length() <= 30 && (normalized.contains("tai sao")
                        || normalized.contains("vi sao") || normalized.contains("why")
                        || normalized.contains("giai thich") || normalized.contains("explain")));
        if (conversational && (!options.isEmpty() || refersToPriorTurn)) {
            return new Plan(Type.CONTEXT_FOLLOW_UP, List.copyOf(options));
        }
        return new Plan(Type.NEW_REQUEST, List.of());
    }

    private static boolean matchesReference(String previousQuestion, String year, String question, String part) {
        String previous = stripAccents(previousQuestion);
        Matcher previousYear = ETS_YEAR.matcher(previous);
        Matcher previousTest = TEST_NUMBER.matcher(previous);
        Matcher previousQuestionNumber = QUESTION_NUMBER.matcher(previous);
        if (!previousYear.find() || !previousTest.find() || !previousQuestionNumber.find()
                || !year.equals(previousYear.group(1)) || !question.equals(previousQuestionNumber.group(1))) {
            return false;
        }
        if (part == null) return true;
        Matcher previousPart = PART_NUMBER.matcher(previous);
        return !previousPart.find() || part.equals(previousPart.group(1));
    }

    private static String stripAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('\u0111', 'd').replace('\u0110', 'D').toLowerCase();
    }
}
