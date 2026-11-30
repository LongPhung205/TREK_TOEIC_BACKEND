package com.phungvanlong.trektoeic.ai.memory;

import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ConversationContextStateTracker {
    private static final int MAX_QUESTION_NUMBERS = 20;
    private static final Duration ACTIVE_CONTEXT_TTL = Duration.ofMinutes(30);
    private static final Pattern EXAM = Pattern.compile("\\b(ets|hackers?)\\b");
    private static final Pattern YEAR = Pattern.compile("\\b(20\\d{2})\\b");
    private static final Pattern TEST_NUMBER = Pattern.compile("\\btest\\s*(\\d+)\\b");
    private static final Pattern PART_NUMBER = Pattern.compile("\\bpart\\s*(\\d+)\\b");
    private static final Pattern QUESTION_NUMBER = Pattern.compile("\\b(?:cau(?:\\s+so)?|question)\\s*#?\\s*(\\d+)\\b");
    private static final Pattern COMPARISON = Pattern.compile("\\b(?:so sanh|compare|comparison|difference|differences)\\b");
    private static final Pattern ANSWER = Pattern.compile("\\b(?:dap an|answer|correct option)\\b");
    private static final Pattern EXPLANATION = Pattern.compile("\\b(?:giai thich|explain|why|vi sao|tai sao)\\b");

    private ConversationContextStateTracker() {}

    public static ConversationContextState rebuild(ConversationContextState persisted,
                                                    List<ConversationMemoryService.Turn> turns) {
        if (persisted != null) {
            ConversationContextState state = copy(persisted);
            syncActiveQuestionReference(state);
            return expireIfNeeded(state, Instant.now());
        }
        ConversationContextState state = new ConversationContextState();
        if (turns != null) for (ConversationMemoryService.Turn turn : turns) state = update(state, turn.question());
        return state;
    }

    public static ConversationContextState update(ConversationContextState current, String question) {
        ConversationContextState state = copy(current);
        String normalized = normalize(question);
        KnownTestSeries detectedSeries = KnownTestSeries.detect(normalized).orElse(null);
        Matcher examMatcher = EXAM.matcher(normalized);
        String explicitExam = detectedSeries != null ? detectedSeries.exam()
                : examMatcher.find() ? examMatcher.group(1).startsWith("hacker") ? "HACKER" : "ETS" : null;
        Integer explicitYear = null;
        if (detectedSeries != null) {
            explicitYear = detectedSeries.year();
        } else if (explicitExam != null) {
            explicitYear = firstInt(YEAR.matcher(normalized));
        }
        Integer explicitTest = firstInt(TEST_NUMBER.matcher(normalized));
        Integer explicitPart = firstInt(PART_NUMBER.matcher(normalized));
        String explicitSeriesCode = detectedSeries == null ? null : detectedSeries.code();

        boolean examChanged = changed(state.getExam(), explicitExam);
        boolean seriesChanged = detectedSeries != null && (state.getSeriesCode() != null
                ? !state.getSeriesCode().equalsIgnoreCase(detectedSeries.code())
                : state.getExam() != null && (!state.getExam().equalsIgnoreCase(detectedSeries.exam())
                        || !Objects.equals(state.getYear(), detectedSeries.year())));
        boolean yearChanged = changed(state.getYear(), explicitYear);
        boolean scopeChanged = examChanged || seriesChanged || yearChanged
                || changed(state.getTestNumber(), explicitTest)
                || changed(state.getPartNumber(), explicitPart);
        if (scopeChanged) {
            state.setQuestionNumbers(new ArrayList<>());
            resetActiveContext(state);
        }
        if (detectedSeries == null && (examChanged || yearChanged)) state.setSeriesCode(null);
        if (examChanged && detectedSeries == null) {
            if (explicitYear == null) state.setYear(null);
            if (explicitTest == null) state.setTestNumber(null);
            if (explicitPart == null) state.setPartNumber(null);
        }
        if (seriesChanged) {
            if (explicitTest == null) state.setTestNumber(null);
            if (explicitPart == null) state.setPartNumber(null);
        }
        if (explicitExam != null) state.setExam(explicitExam);
        if (explicitSeriesCode != null) state.setSeriesCode(explicitSeriesCode);
        if (explicitYear != null) state.setYear(explicitYear);
        if (explicitTest != null) state.setTestNumber(explicitTest);
        if (explicitPart != null) state.setPartNumber(explicitPart);

        Matcher questionMatcher = QUESTION_NUMBER.matcher(normalized);
        List<Integer> numbers = new ArrayList<>();
        while (questionMatcher.find()) {
            addDistinct(numbers, Integer.parseInt(questionMatcher.group(1)));
        }
        for (Integer number : numbers) addDistinct(state.getQuestionNumbers(), number);
        while (state.getQuestionNumbers().size() > MAX_QUESTION_NUMBERS) {
            state.getQuestionNumbers().remove(0);
        }

        if (COMPARISON.matcher(normalized).find()) {
            state.setCurrentIntent("QUESTION_COMPARISON");
        } else if (EXPLANATION.matcher(normalized).find()) {
            state.setCurrentIntent("QUESTION_EXPLANATION");
        } else if (ANSWER.matcher(normalized).find()) {
            state.setCurrentIntent("QUESTION_ANSWER");
        } else if (!numbers.isEmpty()) {
            state.setCurrentIntent("QUESTION_REFERENCE");
        } else if (state.getExam() != null) {
            state.setCurrentIntent("TOEIC_QUERY");
        } else {
            state.setCurrentIntent("GENERAL_CHAT");
        }

        if (state.getPartNumber() != null) {
            state.setTopic("TOEIC_PART_" + state.getPartNumber());
        } else if (state.getExam() != null && state.getTopic() == null) {
            state.setTopic("TOEIC");
        }
        syncActiveQuestionReference(state);
        return state;
    }

    public static void syncActiveQuestionReference(ConversationContextState state) {
        if (state == null) return;
        var active = activeContext(state);
        var reference = active.getQuestionReference();
        if (reference == null) reference = new ConversationContextState.QuestionReference();
        if (state.getQuestionNumbers() != null && !state.getQuestionNumbers().isEmpty()) {
            Integer latestQuestion = state.getQuestionNumbers().get(state.getQuestionNumbers().size() - 1);
            if (!java.util.Objects.equals(reference.getQuestionNumber(), latestQuestion)) {
                active = new ConversationContextState.ActiveContext();
                active.setContextId(java.util.UUID.randomUUID().toString());
                active.setCreatedAt(Instant.now());
                active.setUpdatedAt(Instant.now());
                active.setResolutionStatus(ContextResolutionStatus.NOT_FOUND.name());
                reference = new ConversationContextState.QuestionReference();
                reference.setQuestionNumber(latestQuestion);
            }
        }
        reference.setExam(state.getExam());
        reference.setSeriesCode(state.getSeriesCode());
        reference.setYear(state.getYear());
        reference.setTestNumber(state.getTestNumber());
        reference.setPartNumber(state.getPartNumber());
        active.setQuestionReference(reference);
        state.setActiveContext(active);
    }

    public static ConversationContextState expireIfNeeded(ConversationContextState state, Instant now) {
        if (state == null || state.getActiveContext() == null) return state;
        var active = state.getActiveContext();
        if (active.getQuestionReference() == null || active.getQuestionReference().getQuestionNumber() == null) {
            return state;
        }
        if (active.getUpdatedAt() == null) {
            active.setCreatedAt(active.getCreatedAt() == null ? now : active.getCreatedAt());
            active.setUpdatedAt(now);
        }
        if ("ACTIVE".equalsIgnoreCase(active.getStatus())
                && active.getUpdatedAt().plus(ACTIVE_CONTEXT_TTL).isBefore(now)) {
            active.setStatus("EXPIRED");
            active.setResolutionStatus(ContextResolutionStatus.EXPIRED.name());
        }
        return state;
    }

    public static boolean isUsable(ConversationContextState state) {
        if (state == null || state.getActiveContext() == null) return false;
        var active = state.getActiveContext();
        return "ACTIVE".equalsIgnoreCase(active.getStatus())
                && active.getQuestionReference() != null
                && active.getQuestionReference().getQuestionNumber() != null
                && active.getSourceChunkIds() != null && !active.getSourceChunkIds().isEmpty();
    }

    public static ContextResolutionStatus resolutionStatus(ConversationContextState state) {
        if (state != null && state.getActiveContext() != null) {
            var active = state.getActiveContext();
            if ("EXPIRED".equalsIgnoreCase(active.getStatus())) return ContextResolutionStatus.EXPIRED;
            if ("INVALIDATED".equalsIgnoreCase(active.getStatus())) return ContextResolutionStatus.INVALIDATED;
            if (active.getQuestionReference() != null
                    && active.getQuestionReference().getQuestionNumber() != null
                    && active.getSourceChunkIds() != null && !active.getSourceChunkIds().isEmpty()) {
                return ContextResolutionStatus.MATCHED;
            }
        }
        return state != null && state.getQuestionNumbers() != null && state.getQuestionNumbers().size() > 1
                ? ContextResolutionStatus.AMBIGUOUS : ContextResolutionStatus.NOT_FOUND;
    }

    public static void setCurrentTargetOptions(ConversationContextState state, List<String> options) {
        if (state == null) return;
        var active = activeContext(state);
        active.setCurrentTargetOptions(options == null ? new ArrayList<>() : options.stream()
                .filter(java.util.Objects::nonNull)
                .map(String::toUpperCase)
                .filter(option -> option.matches("[A-D]"))
                .distinct().toList());
        state.setActiveContext(active);
    }

    public static void markResolution(ConversationContextState state, ContextResolutionStatus status) {
        if (state == null || state.getActiveContext() == null) return;
        var active = state.getActiveContext();
        active.setResolutionStatus(status.name());
        if (status == ContextResolutionStatus.INVALIDATED || status == ContextResolutionStatus.EXPIRED) {
            active.setStatus(status.name());
        }
        state.setActiveContext(active);
    }

    public static String contextualizeQuestion(String question, ConversationContextState state, Integer partOverride) {
        StringBuilder context = new StringBuilder();
        String seriesName = KnownTestSeries.fromCode(state.getSeriesCode())
                .map(KnownTestSeries::displayName).orElse(null);
        KnownTestSeries explicitSeries = KnownTestSeries.detect(question).orElse(null);
        boolean alreadyNamesSeries = explicitSeries != null
                && (explicitSeries.code().equalsIgnoreCase(state.getSeriesCode())
                        || (state.getSeriesCode() == null && explicitSeries.exam().equalsIgnoreCase(state.getExam())
                                && Integer.valueOf(explicitSeries.year()).equals(state.getYear())));
        if (seriesName != null && !alreadyNamesSeries) context.append(seriesName).append(' ');
        else {
            if (seriesName == null) {
                if (state.getExam() != null && !alreadyNamesSeries) context.append(state.getExam()).append(' ');
                if (state.getYear() != null && !alreadyNamesSeries) context.append(state.getYear()).append(' ');
            }
        }
        if (state.getTestNumber() != null) context.append("Test ").append(state.getTestNumber()).append(' ');
        Integer part = partOverride != null ? partOverride : state.getPartNumber();
        if (part != null) context.append("Part ").append(part).append(' ');
        return context.append(question.strip()).toString();
    }

    private static ConversationContextState copy(ConversationContextState source) {
        ConversationContextState copy = new ConversationContextState();
        if (source == null) return copy;
        copy.setExam(source.getExam());
        copy.setSeriesCode(source.getSeriesCode());
        copy.setYear(source.getYear());
        copy.setTestNumber(source.getTestNumber());
        copy.setPartNumber(source.getPartNumber());
        copy.setQuestionNumbers(source.getQuestionNumbers() == null
                ? new ArrayList<>() : new ArrayList<>(source.getQuestionNumbers()));
        copy.setCurrentIntent(source.getCurrentIntent());
        copy.setTopic(source.getTopic());
        copy.setActiveContext(source.getActiveContext() == null
                ? new ConversationContextState.ActiveContext() : copyActive(source.getActiveContext()));
        return copy;
    }

    private static ConversationContextState.ActiveContext activeContext(ConversationContextState state) {
        if (state.getActiveContext() == null) state.setActiveContext(new ConversationContextState.ActiveContext());
        return state.getActiveContext();
    }

    private static ConversationContextState.ActiveContext copyActive(
            ConversationContextState.ActiveContext source) {
        var copy = new ConversationContextState.ActiveContext();
        if (source.getQuestionReference() != null) {
            var reference = new ConversationContextState.QuestionReference();
            reference.setExam(source.getQuestionReference().getExam());
            reference.setSeriesCode(source.getQuestionReference().getSeriesCode());
            reference.setYear(source.getQuestionReference().getYear());
            reference.setTestNumber(source.getQuestionReference().getTestNumber());
            reference.setPartNumber(source.getQuestionReference().getPartNumber());
            reference.setQuestionNumber(source.getQuestionReference().getQuestionNumber());
            copy.setQuestionReference(reference);
        }
        copy.setCorrectAnswer(source.getCorrectAnswer());
        copy.setDiscussedOptions(source.getDiscussedOptions() == null
                ? new ArrayList<>() : new ArrayList<>(source.getDiscussedOptions()));
        copy.setContextId(source.getContextId());
        copy.setStatus(source.getStatus());
        copy.setResolutionStatus(source.getResolutionStatus());
        copy.setCurrentTargetOptions(source.getCurrentTargetOptions() == null
                ? new ArrayList<>() : new ArrayList<>(source.getCurrentTargetOptions()));
        copy.setSourceChunkIds(source.getSourceChunkIds() == null
                ? new ArrayList<>() : new ArrayList<>(source.getSourceChunkIds()));
        copy.setSourceContentHashes(source.getSourceContentHashes() == null
                ? new java.util.LinkedHashMap<>() : new java.util.LinkedHashMap<>(source.getSourceContentHashes()));
        copy.setVerifiedFacts(source.getVerifiedFacts() == null
                ? new java.util.LinkedHashMap<>() : source.getVerifiedFacts().entrySet().stream().collect(
                        java.util.stream.Collectors.toMap(Map.Entry::getKey, entry -> {
                            var fact = new ConversationContextState.VerifiedFact();
                            fact.setOptionText(entry.getValue().getOptionText());
                            fact.setKeyStatus(entry.getValue().getKeyStatus());
                            return fact;
                        }, (left, right) -> right, java.util.LinkedHashMap::new)));
        copy.setCreatedAt(source.getCreatedAt());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private static void resetActiveContext(ConversationContextState state) {
        var active = new ConversationContextState.ActiveContext();
        active.setContextId(java.util.UUID.randomUUID().toString());
        active.setCreatedAt(Instant.now());
        active.setUpdatedAt(Instant.now());
        state.setActiveContext(active);
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }

    private static Integer firstInt(Matcher matcher) {
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : null;
    }

    private static boolean changed(Object current, Object incoming) {
        return incoming != null && current != null && !current.equals(incoming);
    }

    private static void addDistinct(List<Integer> values, Integer number) {
        if (!values.contains(number)) values.add(number);
    }
}
