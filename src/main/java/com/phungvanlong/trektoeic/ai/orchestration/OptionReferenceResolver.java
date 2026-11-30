package com.phungvanlong.trektoeic.ai.orchestration;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses option references and request intent without deciding whether a referenced option is correct. */
public final class OptionReferenceResolver {
    public enum Action { EXPLAIN, TRANSLATE, COMPARE, VERIFY }
    public enum MentionedStatus { CORRECT, INCORRECT, UNSPECIFIED }

    public record OptionMention(String option, MentionedStatus mentionedStatus) {}

    public record Resolution(List<OptionMention> options, List<Action> requestedActions,
                             boolean statusQuestion, boolean allOptions) {
        public Resolution {
            options = options == null ? List.of() : List.copyOf(options);
            requestedActions = requestedActions == null ? List.of() : List.copyOf(requestedActions);
        }

        public List<String> optionLetters() {
            return options.stream().map(OptionMention::option).toList();
        }

        public static Resolution empty() {
            return new Resolution(List.of(), List.of(), false, false);
        }
    }

    private static final Pattern OPTION_LABEL = Pattern.compile(
            "\\b(?:dap an|lua chon|phuong an|answer|option|choice)\\s*(?:so\\s*)?[:#(]?\\s*([a-d])\\b");
    private static final Pattern STANDALONE_OPTION = Pattern.compile("\\b([A-D])\\b");
    private static final Pattern OPTION_LIST = Pattern.compile(
            "\\b([a-d])\\s*(?:,|/|&|and|or|va|hoac|voi|with|against|to|vs\\.?|versus)\\s*([a-d])\\b");
    private static final Pattern OPTION_FOLLOW_UP = Pattern.compile(
            "\\b(?:con\\s+(?:(?:dap an|phuong an|lua chon|option|choice)\\s*)?([a-d])"
                    + "(?:\\s+(?:thi sao|the nao|thi the nao|thi the nao nhi))?"
                    + "|the\\s+con\\s+([a-d])(?:\\s+(?:thi sao|the nao))?"
                    + "|what about\\s+(?:option\\s*)?([a-d])|how about\\s+(?:option\\s*)?([a-d]))\\b");
    private static final Pattern OPTION_ACTION_REFERENCE = Pattern.compile(
            "\\b(?:why|explain|translate|analyze|analysis|compare|giai thich|phan tich|dich|tai sao|vi sao)\\b"
                    + ".{0,35}\\b(?:option\\s*)?([a-d])\\s*(?=[?!.:,;]|$)");
    private static final Pattern LETTER_STATUS = Pattern.compile(
            "\\b([a-d])\\s*(?:(?:is|are|be|la|lai|moi|thuc su)\\s+)?(?:(not|khong)\\s+)?"
                    + "(correct|right|dung|incorrect|wrong|sai)\\b");
    private static final Pattern CORRECT_STATUS = Pattern.compile("\\b(?:correct|right|dung)\\b");
    private static final Pattern INCORRECT_STATUS = Pattern.compile("\\b(?:incorrect|wrong|sai)\\b");
    private static final Pattern ALL_OPTIONS = Pattern.compile(
            "\\b(?:all\\s+(?:four|4)\\s+(?:answers?|options?|choices?)|"
                    + "(?:ca|tat ca)\\s+(?:bon|4)\\s+(?:dap an|lua chon|phuong an))\\b");
    private static final Pattern EACH_OPTION = Pattern.compile(
            "(?iu)\\b(?:giai thich|phan tich|explain|analy[sz]e|compare|dich)\\b"
                    + ".{0,50}\\b(?:tung|moi|ca bon|ca 4|each|every|all four|all 4)\\b"
                    + ".{0,30}\\b(?:lua chon|phuong an|dap an|options?|choices?|answers?)\\b");
    private static final Pattern DETAILED_QUESTION = Pattern.compile(
            "(?iu)\\b(?:giai thich|phan tich|explain|analy[sz]e)\\b"
                    + ".{0,30}\\b(?:chi tiet|detailed|in detail)\\b"
                    + ".{0,30}\\b(?:cau|question)\\s*#?\\s*\\d+\\b");
    private static final Pattern EXPLAIN = Pattern.compile(
            "\\b(?:explain|explanation|why|what is wrong|where is the mistake|analyze|analysis|"
                    + "phan tich|giai thich|chua hieu|khong hieu|o dau|vi sao|tai sao)\\b");
    private static final Pattern TRANSLATE = Pattern.compile("\\b(?:translate|translation|dich)\\b");
    private static final Pattern COMPARE = Pattern.compile(
            "\\b(?:compare|comparison|so sanh|phan biet|khac nhau|difference|distinguish|differentiate|tell apart)\\b");
    private static final Pattern CHECK_QUESTION = Pattern.compile(
            "(?iu)^\\s*(?:co phai|is|are|does|do|did|can|could|should)\\b");

    private OptionReferenceResolver() {}

    public static Resolution resolve(String text) {
        String normalized = normalize(text);
        boolean allOptions = ALL_OPTIONS.matcher(normalized).find()
                || EACH_OPTION.matcher(normalized).find()
                || DETAILED_QUESTION.matcher(normalized).find();
        LinkedHashSet<String> referenced = new LinkedHashSet<>();
        Matcher labelMatcher = OPTION_LABEL.matcher(normalized);
        while (labelMatcher.find()) referenced.add(labelMatcher.group(1).toUpperCase(Locale.ROOT));
        Matcher listMatcher = OPTION_LIST.matcher(normalized);
        while (listMatcher.find()) {
            referenced.add(listMatcher.group(1).toUpperCase(Locale.ROOT));
            referenced.add(listMatcher.group(2).toUpperCase(Locale.ROOT));
        }
        Matcher followUpMatcher = OPTION_FOLLOW_UP.matcher(normalized);
        boolean optionFollowUp = followUpMatcher.find();
        if (optionFollowUp) referenced.add(firstGroup(followUpMatcher).toUpperCase(Locale.ROOT));
        Matcher actionReferenceMatcher = OPTION_ACTION_REFERENCE.matcher(normalized);
        while (actionReferenceMatcher.find()) referenced.add(actionReferenceMatcher.group(1).toUpperCase(Locale.ROOT));

        boolean correctMentioned = CORRECT_STATUS.matcher(normalized).find();
        boolean incorrectMentioned = INCORRECT_STATUS.matcher(normalized).find();
        boolean statusQuestionCue = normalized.contains("?") || CHECK_QUESTION.matcher(normalized).find();
        boolean optionContext = optionFollowUp || !referenced.isEmpty() || allOptions || COMPARE.matcher(normalized).find()
                || ((correctMentioned || incorrectMentioned) && statusQuestionCue);
        if (optionContext) {
            Matcher optionMatcher = STANDALONE_OPTION.matcher(text == null ? "" : text);
            while (optionMatcher.find()) referenced.add(optionMatcher.group(1).toUpperCase(Locale.ROOT));
        }
        if (allOptions) referenced.clear();
        List<Action> actions = new ArrayList<>();
        if (EXPLAIN.matcher(normalized).find()) actions.add(Action.EXPLAIN);
        if (optionFollowUp && actions.isEmpty()) actions.add(Action.EXPLAIN);
        if (TRANSLATE.matcher(normalized).find()) actions.add(Action.TRANSLATE);
        if (COMPARE.matcher(normalized).find()) actions.add(Action.COMPARE);

        Map<String, MentionedStatus> statusesByOption = new LinkedHashMap<>();
        Matcher statusMatcher = LETTER_STATUS.matcher(normalized);
        while (statusMatcher.find()) {
            String option = statusMatcher.group(1).toUpperCase(Locale.ROOT);
            MentionedStatus status = statusQuestionCue ? MentionedStatus.UNSPECIFIED
                    : mapStatus(statusMatcher.group(3), statusMatcher.group(2) != null);
            statusesByOption.put(option, status);
            referenced.add(option);
        }

        MentionedStatus globalStatus = statusQuestionCue || correctMentioned == incorrectMentioned
                ? MentionedStatus.UNSPECIFIED
                : correctMentioned ? MentionedStatus.CORRECT : MentionedStatus.INCORRECT;
        if (!statusQuestionCue && statusesByOption.isEmpty() && globalStatus != MentionedStatus.UNSPECIFIED) {
            for (String option : referenced) statusesByOption.put(option, globalStatus);
        }

        boolean mentionsStatus = correctMentioned || incorrectMentioned || !statusesByOption.isEmpty();
        boolean statusQuestion = !referenced.isEmpty() && mentionsStatus && statusQuestionCue;
        if (statusQuestion && !actions.contains(Action.VERIFY)) actions.add(Action.VERIFY);

        List<OptionMention> options = referenced.stream()
                .map(option -> new OptionMention(option, statusesByOption.getOrDefault(
                        option, MentionedStatus.UNSPECIFIED)))
                .toList();
        return new Resolution(options, actions, statusQuestion, allOptions);
    }

    private static MentionedStatus mapStatus(String status, boolean negated) {
        boolean positive = status.equals("correct") || status.equals("right") || status.equals("dung");
        if (negated) positive = !positive;
        return positive ? MentionedStatus.CORRECT : MentionedStatus.INCORRECT;
    }

    private static String firstGroup(Matcher matcher) {
        for (int group = 1; group <= matcher.groupCount(); group++) {
            if (matcher.group(group) != null) return matcher.group(group);
        }
        return "";
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }
}
