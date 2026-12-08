package com.phungvanlong.trektoeic.ai.orchestration;

import com.phungvanlong.trektoeic.ai.memory.ConversationMemoryService;
import com.phungvanlong.trektoeic.ai.memory.ConversationContextState;
import com.phungvanlong.trektoeic.ai.memory.ConversationContextStateTracker;
import com.phungvanlong.trektoeic.ai.memory.ContextResolutionStatus;
import com.phungvanlong.trektoeic.ai.memory.KnownTestSeries;
import java.text.Normalizer;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Routes clear conversational follow-ups to the last grounded context before document retrieval. */
public final class ConversationRequestRouter {
    public enum Type { CONTEXT_FOLLOW_UP, CONTEXT_COMPARISON, CONTEXTUALIZED_REQUEST,
        NEW_REQUEST, CLARIFY_TEST, CLARIFY_CONTEXT, RESOLVED_CLARIFICATION }

    public record Plan(Type type, List<String> targetOptions, int contextTurnIndex, String resolvedQuestion,
                       String missingField, List<Integer> contextQuestionNumbers,
                       OptionReferenceResolver.Resolution optionReference, ConversationIntent intent) {
        public Plan {
            targetOptions = targetOptions == null ? List.of() : List.copyOf(targetOptions);
            contextQuestionNumbers = contextQuestionNumbers == null ? List.of() : List.copyOf(contextQuestionNumbers);
            optionReference = optionReference == null ? OptionReferenceResolver.Resolution.empty() : optionReference;
            intent = intent == null ? ConversationIntent.GENERAL_CHAT : intent;
        }

        public Plan(Type type, List<String> targetOptions, int contextTurnIndex, String resolvedQuestion,
                    String missingField, List<Integer> contextQuestionNumbers,
                    OptionReferenceResolver.Resolution optionReference) {
            this(type, targetOptions, contextTurnIndex, resolvedQuestion, missingField, contextQuestionNumbers,
                    optionReference, ConversationIntent.GENERAL_CHAT);
        }

        public Plan(Type type, List<String> targetOptions) {
            this(type, targetOptions, -1, null, null, List.of(), OptionReferenceResolver.Resolution.empty(),
                    ConversationIntent.GENERAL_CHAT);
        }

        public Plan(Type type, List<String> targetOptions, int contextTurnIndex) {
            this(type, targetOptions, contextTurnIndex, null, null, List.of(), OptionReferenceResolver.Resolution.empty(),
                    ConversationIntent.GENERAL_CHAT);
        }

        public Plan(Type type, List<String> targetOptions, int contextTurnIndex, String resolvedQuestion,
                    String missingField) {
            this(type, targetOptions, contextTurnIndex, resolvedQuestion, missingField, List.of(),
                    OptionReferenceResolver.Resolution.empty(), ConversationIntent.GENERAL_CHAT);
        }

        public Plan(Type type, List<String> targetOptions, int contextTurnIndex, String resolvedQuestion,
                    String missingField, List<Integer> contextQuestionNumbers) {
            this(type, targetOptions, contextTurnIndex, resolvedQuestion, missingField, contextQuestionNumbers,
                    OptionReferenceResolver.Resolution.empty(), ConversationIntent.GENERAL_CHAT);
        }

        public Plan withTargetOptions(List<String> options) {
            return new Plan(type, options, contextTurnIndex, resolvedQuestion, missingField,
                    contextQuestionNumbers, optionReference, intent);
        }
    }

    public static Plan clarifyContext(String question, OptionReferenceResolver.Resolution options,
                                      ContextResolutionStatus status) {
        return new Plan(Type.CLARIFY_CONTEXT, options == null ? List.of() : options.optionLetters(), -1,
                null, status == null ? ContextResolutionStatus.NOT_FOUND.name() : status.name(), List.of(),
                options, ConversationIntent.CLARIFICATION);
    }

    private static final Pattern EXAM_REFERENCE = Pattern.compile(
            "(?iu)\\b(?:ets|20\\d{2}|hacker(?:s)?(?:\\s*toeic)?(?:\\s*(?:book|volume|vol))?(?:[\\s_-]*[23])?|"
                    + "test\\s*\\d+|part\\s*\\d+|cau\\s*\\d+|question\\s*\\d+)\\b");
    private static final Pattern ETS_YEAR = Pattern.compile("(?iu)\\bets[\\s_-]*(20\\d{2})\\b");
    private static final Pattern TEST_NUMBER = Pattern.compile("(?iu)\\btest\\s*(\\d+)\\b");
    private static final Pattern TEST_ANSWER = Pattern.compile("(?iu)\\btest\\s*(\\d+)\\b");
    private static final Pattern BARE_NUMBER_ANSWER = Pattern.compile("^\\s*(\\d+)\\s*[.!]?\\s*$");
    private static final Pattern QUESTION_NUMBER = Pattern.compile("(?iu)\\b(?:cau(?:\\s+so)?|question)\\s*#?\\s*(\\d+)\\b");
    private static final Pattern PART_NUMBER = Pattern.compile("(?iu)\\bpart\\s*(\\d+)\\b");
    private static final Pattern COMPARISON_CUE = Pattern.compile(
            "(?iu)\\b(?:so sanh|phan biet|compare|comparison|difference|differences|giong nhau|khac nhau|similar|distinguish|differentiate|tell apart)\\b");
    private static final Pattern QUESTION_REFERENCE_CUE = Pattern.compile("(?iu)\\b(?:cau|question|questions|dang cau|question type)\\b");
    private static final Pattern QUESTION_TYPE_REQUEST = Pattern.compile(
            "(?iu)(?:\\b(?:dang|loai)\\s+(?:cau\\s+)?(?:cau\\s*)?\\d+\\b"
                    + "|\\b(?:cau|questions?)\\s*#?\\s*\\d+(?:\\s*(?:va|and|,|&)?\\s*"
                    + "(?:cau|questions?)?\\s*#?\\s*\\d+)*\\b.{0,40}"
                    + "\\b(?:dang|loai|question type|type of question)\\b"
                    + "|\\b(?:thuoc dang|la dang|dang gi|dang nao|what type|which type)\\b.{0,30}"
                    + "\\b(?:cau|question)\\b)");
    private static final Pattern FOLLOW_UP_CUE = Pattern.compile(
            "(?iu)\\b(?:tai sao|vi sao|why|giai thich|explain|dich|translate|so sanh|phan biet|"
                    + "compare|tell me more|elaborate|phan tich tiep)\\b");
    private static final Pattern CONTEXT_REFERENCE = Pattern.compile(
            "(?iu)\\b(?:cau nay|cau do|dap an nay|phuong an nay|lua chon nay|"
                    + "hai cum tu do|hai tu do|two phrases|those phrases|that answer|this answer|"
                    + "more detail|giai thich ky hon|explain more|translate this|dich cau nay)\\b");

    private ConversationRequestRouter() {}

    public static Plan route(String question, List<ConversationMemoryService.Turn> turns) {
        return route(question, turns, null);
    }

        public static Plan route(String question, List<ConversationMemoryService.Turn> turns,
                             ConversationContextState contextState) {
        String normalized = stripAccents(question);
        OptionReferenceResolver.Resolution optionReference = OptionReferenceResolver.resolve(question);
        List<String> options = optionReference.optionLetters();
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
                    return createPlan(question, Type.RESOLVED_CLARIFICATION, options, -1,
                            resolved, null, List.of(), optionReference);
                }
                return createPlan(question, Type.CLARIFY_TEST, options, -1, pending.originalQuestion(),
                        "TEST_NUMBER", List.of(), optionReference);
            }
        }
        List<Integer> explicitQuestionNumbers = questionNumbers(question);
        if (contextState != null && COMPARISON_CUE.matcher(normalized).find()
                && QUESTION_REFERENCE_CUE.matcher(normalized).find()) {
            List<Integer> comparisonNumbers = explicitQuestionNumbers.size() >= 2 ? explicitQuestionNumbers
                    : latestTwo(contextState.getQuestionNumbers());
            if (comparisonNumbers.size() >= 2) {
                return createPlan(question, Type.CONTEXT_COMPARISON, options, -1, null, null,
                        comparisonNumbers, optionReference);
            }
        }
        if (contextState != null && explicitQuestionNumbers.isEmpty()
                && COMPARISON_CUE.matcher(normalized).find()
                && ConversationContextStateTracker.isUsable(contextState)
                && contextState.getActiveContext() != null
                && contextState.getActiveContext().getDiscussedOptions() != null
                && contextState.getActiveContext().getDiscussedOptions().size() >= 2) {
            List<String> discussed = contextState.getActiveContext().getDiscussedOptions();
            List<String> discussedOptions = List.copyOf(
                    discussed.subList(Math.max(0, discussed.size() - 2), discussed.size()));
            var mentions = discussedOptions.stream().map(option -> new OptionReferenceResolver.OptionMention(
                    option, OptionReferenceResolver.MentionedStatus.UNSPECIFIED)).toList();
            var reference = new OptionReferenceResolver.Resolution(mentions,
                    List.of(OptionReferenceResolver.Action.COMPARE), false, false);
            Integer activeQuestion = contextState.getActiveContext().getQuestionReference() == null ? null
                    : contextState.getActiveContext().getQuestionReference().getQuestionNumber();
            return new Plan(Type.CONTEXT_FOLLOW_UP, discussedOptions, -1, null, null,
                    activeQuestion == null ? List.of() : List.of(activeQuestion), reference,
                    ConversationIntent.OPTION_COMPARISON);
        }
        if (contextState != null && contextState.getExam() != null && contextState.getYear() != null
                && contextState.getTestNumber() != null && !explicitQuestionNumbers.isEmpty()
                && !TEST_NUMBER.matcher(normalized).find()) {
            KnownTestSeries explicitSeries = KnownTestSeries.detect(normalized).orElse(null);
            Matcher yearMatcher = ETS_YEAR.matcher(normalized);
            Matcher partMatcher = PART_NUMBER.matcher(normalized);
            Integer explicitYear = yearMatcher.find() ? Integer.valueOf(yearMatcher.group(1)) : null;
            Integer explicitPart = partMatcher.find() ? Integer.valueOf(partMatcher.group(1)) : null;
            boolean matchingYear = explicitYear == null || contextState.getYear().equals(explicitYear);
            boolean matchingSeries = explicitSeries == null
                    || (contextState.getSeriesCode() != null
                            ? explicitSeries.code().equalsIgnoreCase(contextState.getSeriesCode())
                            : explicitSeries.exam().equalsIgnoreCase(contextState.getExam())
                                    && Integer.valueOf(explicitSeries.year()).equals(contextState.getYear()));
            if (matchingYear && matchingSeries) {
                return createPlan(question, Type.CONTEXTUALIZED_REQUEST, options, -1,
                        ConversationContextStateTracker.contextualizeQuestion(question, contextState, explicitPart),
                        null, explicitQuestionNumbers, optionReference);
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
                    return createPlan(question, Type.CONTEXT_FOLLOW_UP, options, i, null, null, List.of(), optionReference);
                }
            }
            return createPlan(question, Type.CLARIFY_TEST, options, -1, question, "TEST_NUMBER", List.of(), optionReference);
        }
        if (EXAM_REFERENCE.matcher(stripAccents(question)).find()) {
            return createPlan(question, Type.NEW_REQUEST, options, -1, null, null, List.of(), optionReference);
        }
        boolean conversational = FOLLOW_UP_CUE.matcher(normalized).find()
                || CONTEXT_REFERENCE.matcher(normalized).find()
                || !optionReference.requestedActions().isEmpty() || !options.isEmpty();
        if (conversational) {
            if (!ConversationContextStateTracker.isUsable(contextState)) {
                ContextResolutionStatus status = ConversationContextStateTracker.resolutionStatus(contextState);
                if (status == ContextResolutionStatus.MATCHED) status = ContextResolutionStatus.INVALIDATED;
                return createPlan(question, Type.CLARIFY_CONTEXT, options, -1, null,
                        status.name(), List.of(), optionReference);
            }
            Integer activeQuestion = contextState.getActiveContext().getQuestionReference().getQuestionNumber();
            return new Plan(Type.CONTEXT_FOLLOW_UP, options, -1, null, null,
                    activeQuestion == null ? List.of() : List.of(activeQuestion), optionReference,
                    classifyIntent(question, Type.CONTEXT_FOLLOW_UP, optionReference));
        }
        if (turns.isEmpty()) {
            return createPlan(question, Type.NEW_REQUEST, options, -1, null, null, List.of(), optionReference);
        }
        return createPlan(question, Type.NEW_REQUEST, options, -1, null, null, List.of(), optionReference);
    }

    private static Plan createPlan(String question, Type type, List<String> targetOptions, int contextTurnIndex,
                                   String resolvedQuestion, String missingField,
                                   List<Integer> contextQuestionNumbers,
                                   OptionReferenceResolver.Resolution optionReference) {
        return new Plan(type, targetOptions, contextTurnIndex, resolvedQuestion, missingField,
                contextQuestionNumbers, optionReference, classifyIntent(question, type, optionReference));
    }

    static ConversationIntent classifyIntent(String question, Type routeType,
                                              OptionReferenceResolver.Resolution optionReference) {
        String normalized = stripAccents(question);
        OptionReferenceResolver.Resolution options = optionReference == null
                ? OptionReferenceResolver.Resolution.empty() : optionReference;
        if (routeType == Type.CLARIFY_TEST || routeType == Type.CLARIFY_CONTEXT) {
            return ConversationIntent.CLARIFICATION;
        }
        if (QUESTION_TYPE_REQUEST.matcher(normalized).find()
                || matches(normalized, "\\b(?:cau|question)\\s*(?:nay|do)?\\s*(?:thuoc dang|la dang|dang gi|loai gi|dang nao|loai nao|what type|which type)\\b")) {
            return ConversationIntent.QUESTION_CLASSIFICATION;
        }
        if (options.allOptions() && options.requestedActions().contains(OptionReferenceResolver.Action.EXPLAIN)) {
            return ConversationIntent.OPTION_EXPLANATION;
        }
        if (options.allOptions() && options.requestedActions().contains(OptionReferenceResolver.Action.TRANSLATE)) {
            return ConversationIntent.OPTION_TRANSLATION;
        }
        if (!options.options().isEmpty()) {
            if (options.requestedActions().contains(OptionReferenceResolver.Action.EXPLAIN)) {
                boolean incorrect = options.options().stream().anyMatch(option ->
                        option.mentionedStatus() == OptionReferenceResolver.MentionedStatus.INCORRECT);
                boolean correct = options.options().stream().anyMatch(option ->
                        option.mentionedStatus() == OptionReferenceResolver.MentionedStatus.CORRECT);
                if (correct && !incorrect) return ConversationIntent.ANSWER_EXPLANATION;
                return ConversationIntent.OPTION_EXPLANATION;
            }
            if (options.requestedActions().contains(OptionReferenceResolver.Action.COMPARE)
                    && (options.options().size() > 1 || options.allOptions())) {
                return ConversationIntent.OPTION_COMPARISON;
            }
            if (options.requestedActions().contains(OptionReferenceResolver.Action.TRANSLATE)) {
                return ConversationIntent.OPTION_TRANSLATION;
            }
            if (options.statusQuestion()) return ConversationIntent.ANSWER_EXPLANATION;
        }
        if (matches(normalized, "\\b(?:so sanh|compare|comparison|similar|different|khac nhau|giong nhau)\\b")
                && matches(normalized, "\\b(?:cau|question|questions)\\b")) {
            return ConversationIntent.QUESTION_COMPARISON;
        }
        if (matches(normalized, "\\b(?:tom tat|summary|summarize|summarise|noi dung chinh)\\b")) {
            return ConversationIntent.QUESTION_SUMMARY;
        }
        if (matches(normalized, "\\b(?:dich|translate|translation)\\b")) {
            return ConversationIntent.QUESTION_TRANSLATION;
        }
        if (matches(normalized, "\\b(?:tai sao|vi sao|why|giai thich|explain)\\b")
                && matches(normalized, "\\b(?:dap an|answer|correct|dung)\\b")) {
            return ConversationIntent.ANSWER_EXPLANATION;
        }
        if (matches(normalized, "\\b(?:cau tiep theo|cau ke tiep|next question|continue to next)\\b")) {
            return ConversationIntent.NEXT_QUESTION;
        }
        if (matches(normalized, "\\b(?:cau truoc|cau hoi truoc|previous question|last question)\\b")) {
            return ConversationIntent.PREVIOUS_QUESTION;
        }
        if (matches(normalized, "\\b(?:cau|question)\\s*(?:so\\s*)?#?\\s*\\d+\\b")) {
            if (matches(normalized, "\\b(?:dap an|answer|correct answer|answer key)\\b")) {
                return ConversationIntent.ANSWER_LOOKUP;
            }
            return ConversationIntent.SPECIFIC_QUESTION_REFERENCE;
        }
        if (matches(normalized, "\\b(?:dap an|answer|answer key|correct answer)\\b")
                && matches(normalized, "\\b(?:la gi|what is|which|answer|dap an)\\b")) {
            return ConversationIntent.ANSWER_LOOKUP;
        }
        if (matches(normalized, "\\b(?:ngu phap|grammar|cau truc ngu phap)\\b")) {
            return ConversationIntent.GRAMMAR_EXPLANATION;
        }
        if (matches(normalized, "\\b(?:tu vung|vocabulary|word meaning|nghia cua tu)\\b")) {
            return ConversationIntent.VOCABULARY_EXPLANATION;
        }
        if (matches(normalized, "\\b(?:la gi|what is|what does)\\b")
                && matches(normalized, "\\b(?:toeic|part|person action|photograph|inference|distractor)\\b")) {
            return ConversationIntent.TOEIC_KNOWLEDGE;
        }
        if (matches(normalized, "\\b(?:doi chu de|chu de khac|new topic|change topic|instead)\\b")) {
            return ConversationIntent.TOPIC_CHANGE;
        }
        if (routeType == Type.RESOLVED_CLARIFICATION) return ConversationIntent.SPECIFIC_QUESTION_REFERENCE;
        return ConversationIntent.GENERAL_CHAT;
    }

    private static boolean matches(String value, String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(value).find();
    }

    public static List<Integer> questionNumbers(String question) {
        Matcher matcher = QUESTION_NUMBER.matcher(stripAccents(question));
        var numbers = new LinkedHashSet<Integer>();
        while (matcher.find()) numbers.add(Integer.valueOf(matcher.group(1)));
        return List.copyOf(numbers);
    }

    private static List<Integer> latestTwo(List<Integer> questionNumbers) {
        if (questionNumbers == null || questionNumbers.size() < 2) return List.of();
        return List.copyOf(questionNumbers.subList(questionNumbers.size() - 2, questionNumbers.size()));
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
