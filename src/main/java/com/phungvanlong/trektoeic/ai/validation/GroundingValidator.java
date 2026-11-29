package com.phungvanlong.trektoeic.ai.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.phungvanlong.trektoeic.ai.generation.AnswerExplanation;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GroundingValidator {
    private static final Pattern ANSWER_KEY = Pattern.compile(
            "(?iu)(?:\\u0111\\u00E1p\\s*\\u00E1n(?:\\s*\\u0111\\u00FAng)?|answer(?:\\s*key)?|correct\\s*answer)"
                    + "\\s*[:：-]?\\s*\\(?\\s*([A-D])\\b");
    private static final Pattern QUESTION_NUMBER = Pattern.compile("(?iu)(?:c\\u00E2u|question)\\s*(\\d+)\\b");
    private static final Set<String> ERROR_TYPES = Set.of("NOT_MENTIONED", "CONTRADICTED", "WRONG_ENTITY",
            "WRONG_TIME", "WRONG_PLACE", "WRONG_ACTION", "OTHER", "UNVERIFIABLE");

    private GroundingValidator() {}

    public record Citation(long chunkId, String quote) {}
    public record Claim(String text, List<Citation> citations) {}

    public static Optional<List<Claim>> validate(JsonNode draft, List<VectorStore.Hit> context) {
        if (draft == null || !draft.isObject()) return Optional.empty();
        var claims = draft.path("claims");
        if (!claims.isArray() || claims.isEmpty() || claims.size() > 12) return Optional.empty();
        List<Claim> accepted = new ArrayList<>();
        for (var claim : claims) {
            var text = claim.path("text");
            var refs = claim.path("citations");
            if (!text.isTextual() || text.asText().isBlank() || text.asText().length() > 2000
                    || !refs.isArray() || refs.isEmpty() || refs.size() > 5) continue;
            List<Citation> citations = new ArrayList<>();
            boolean valid = true;
            for (var ref : refs) {
                var id = ref.path("chunkId");
                var quote = ref.path("quote");
                if (!id.isIntegralNumber() || !id.canConvertToLong() || !quote.isTextual()
                        || quote.asText().isBlank() || quote.asText().length() > 1000
                        || context.stream().noneMatch(hit -> hit.source().chunkId() == id.longValue()
                            && hit.text().contains(quote.asText()))) {
                    valid = false;
                    break;
                }
                citations.add(new Citation(id.longValue(), quote.asText()));
            }
            if (valid) accepted.add(new Claim(text.asText().strip(), citations));
        }
        return accepted.isEmpty() ? Optional.empty() : Optional.of(List.copyOf(accepted));
    }

    public static List<Claim> supportedClaims(JsonNode verdict, List<Claim> claims) {
        var results = verdict == null ? null : verdict.path("supported");
        if (results == null || !results.isArray() || results.size() != claims.size()) return List.of();
        List<Claim> supported = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            if (results.get(i).isBoolean() && results.get(i).booleanValue()) supported.add(claims.get(i));
        }
        return List.copyOf(supported);
    }

    public static Optional<AnswerExplanation> validateExplanation(JsonNode node, List<VectorStore.Hit> context) {
        if (node == null || !node.isObject()) return Optional.empty();
        var answer = node.path("correctAnswer");
        var detail = node.path("correctExplanation");
        var options = node.path("optionAnalysis");
        if (!answer.isTextual() || !answer.asText().matches("[A-D]")
                || !detail.isObject() || !options.isArray() || options.size() != 4) return Optional.empty();

        String correctAnswer = answer.asText();
        if (!sourceAnswerKey(context).filter(correctAnswer::equals).isPresent()) return Optional.empty();
        Integer questionNumber = optionalQuestionNumber(node.path("questionNumber"));
        if (node.hasNonNull("questionNumber") && questionNumber == null) return Optional.empty();
        if (questionNumber != null && !sourceHasQuestion(context, questionNumber)) return Optional.empty();

        var correctDetail = validateDetail(detail, context);
        if (correctDetail.isEmpty()) return Optional.empty();

        Set<String> seen = new HashSet<>();
        List<AnswerExplanation.OptionAnalysis> validatedOptions = new ArrayList<>();
        for (var option : options) {
            var label = option.path("option");
            var optionText = option.path("optionText");
            var isCorrect = option.path("isCorrect");
            var errorType = option.path("errorType");
            var explanation = option.path("explanation");
            var translation = option.path("translation");
            if (!label.isTextual() || !label.asText().matches("[A-D]") || !seen.add(label.asText())
                    || !optionText.isTextual() || optionText.asText().isBlank() || optionText.asText().length() > 500
                    || !containsSourceText(context, optionText.asText()) || !isCorrect.isBoolean()
                    || !explanation.isTextual() || explanation.asText().isBlank() || explanation.asText().length() > 1200
                    || !translation.isTextual() || translation.asText().length() > 500) return Optional.empty();

            boolean correct = label.asText().equals(correctAnswer);
            if (isCorrect.booleanValue() != correct) return Optional.empty();
            String type = null;
            if (correct) {
                if (!errorType.isNull() && !errorType.isMissingNode()) return Optional.empty();
            } else {
                if (!errorType.isTextual() || !ERROR_TYPES.contains(errorType.asText())) return Optional.empty();
                type = errorType.asText();
            }
            boolean notMentioned = !correct && "NOT_MENTIONED".equals(type);
            boolean unverifiable = !correct && "UNVERIFIABLE".equals(type);
            var evidence = validateEvidence(option.path("evidence"), context,
                    notMentioned || unverifiable, notMentioned);
            if (evidence.isEmpty()) return Optional.empty();
            validatedOptions.add(new AnswerExplanation.OptionAnalysis(label.asText(), optionText.asText().strip(),
                    correct, type, explanation.asText().strip(), translation.asText().strip(), evidence.get()));
        }
        if (!seen.equals(Set.of("A", "B", "C", "D"))) return Optional.empty();
        var limitations = node.path("sourceLimitations");
        if (!limitations.isTextual() || limitations.asText().length() > 500) return Optional.empty();
        return Optional.of(new AnswerExplanation(questionNumber, correctAnswer, correctDetail.get(),
                List.copyOf(validatedOptions), limitations.asText().strip()));
    }

    public static boolean hasAnswerableMultipleChoice(List<VectorStore.Hit> context) {
        if (context.isEmpty()) return false;
        String text = context.get(0).text();
        Matcher question = QUESTION_NUMBER.matcher(text);
        if (!question.find() || !ANSWER_KEY.matcher(text).find()) return false;
        String questionId = question.group(1);
        Pattern questionLabel = Pattern.compile("(?iu)(?:c\\u00E2u|question)\\s*" + questionId + "\\s*:");
        if (!questionLabel.matcher(text).find()) return false;
        Set<String> choices = new HashSet<>();
        for (String label : List.of("A", "B", "C", "D")) {
            Pattern option = Pattern.compile("(?:\\(" + label + "\\)|^\\h*" + label + "[.):])"
                            + "\\s*(?!\\([A-D]\\)|\\u0111\\u00E1p)(?=\\p{L}).+",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.MULTILINE);
            if (option.matcher(text).find()) choices.add(label);
        }
        return choices.equals(Set.of("A", "B", "C", "D"));
    }

    private static Optional<AnswerExplanation.ExplanationDetail> validateDetail(
            JsonNode detail, List<VectorStore.Hit> context) {
        var text = detail.path("text");
        var translation = detail.path("translation");
        var evidence = validateEvidence(detail.path("evidence"), context, false, false);
        if (!text.isTextual() || text.asText().isBlank() || text.asText().length() > 1200
                || !translation.isTextual() || translation.asText().length() > 500 || evidence.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new AnswerExplanation.ExplanationDetail(text.asText().strip(), translation.asText().strip(),
                evidence.get()));
    }

    private static Optional<List<AnswerExplanation.Evidence>> validateEvidence(
            JsonNode refs, List<VectorStore.Hit> context, boolean allowNoQuote, boolean requireCompletePassage) {
        if (requireCompletePassage && !isCompletePassage(context)) return Optional.empty();
        if (!refs.isArray() || refs.size() > 4 || (requireCompletePassage && !refs.isEmpty())
                || (!allowNoQuote && refs.isEmpty())) return Optional.empty();
        List<AnswerExplanation.Evidence> evidence = new ArrayList<>();
        for (var ref : refs) {
            var id = ref.path("chunkId");
            var quote = ref.path("quote");
            if (!id.isIntegralNumber() || !id.canConvertToLong() || !quote.isTextual()
                    || quote.asText().isBlank() || quote.asText().length() > 700
                    || context.stream().noneMatch(hit -> hit.source().chunkId() == id.longValue()
                        && hit.text().contains(quote.asText()))) return Optional.empty();
            evidence.add(new AnswerExplanation.Evidence(id.longValue(), quote.asText()));
        }
        return Optional.of(List.copyOf(evidence));
    }

    private static Optional<String> sourceAnswerKey(List<VectorStore.Hit> context) {
        if (context.isEmpty()) return Optional.empty();
        Matcher matcher = ANSWER_KEY.matcher(context.get(0).text());
        return matcher.find() ? Optional.of(matcher.group(1).toUpperCase(Locale.ROOT)) : Optional.empty();
    }

    private static boolean sourceHasQuestion(List<VectorStore.Hit> context, int questionNumber) {
        Pattern pattern = Pattern.compile("(?iu)(?:c\\u00E2u|question)\\s+" + questionNumber + "\\s*:");
        return !context.isEmpty() && pattern.matcher(context.get(0).text()).find();
    }

    private static Integer optionalQuestionNumber(JsonNode node) {
        if (node.isNull() || node.isMissingNode()) return null;
        return node.isIntegralNumber() && node.canConvertToInt() && node.intValue() > 0
                ? node.intValue() : null;
    }

    private static boolean containsSourceText(List<VectorStore.Hit> context, String expected) {
        if (context.isEmpty()) return false;
        String option = expected.strip().replaceFirst("(?iu)^\\([A-D]\\)\\s*", "")
                .replaceFirst("(?iu)^[A-D][.):]\\s*", "");
        String normalizedOption = normalizeOption(option);
        return !normalizedOption.isEmpty() && normalizeOption(context.get(0).text()).contains(normalizedOption);
    }

    private static String normalizeOption(String text) {
        return text.strip().replaceAll("\\s+([.,!?;:])", "$1")
                .replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static boolean isCompletePassage(List<VectorStore.Hit> context) {
        return !context.isEmpty() && context.get(0).text().contains("[PASSAGE_CONTEXT_COMPLETE]");
    }

    public static boolean supported(JsonNode verdict, int count) {
        if (verdict == null || !verdict.isObject()) return false;
        var results = verdict.path("supported");
        if (!results.isArray() || results.size() != count) return false;
        for (var result : results) if (!result.isBoolean() || !result.booleanValue()) return false;
        return true;
    }

    public static boolean supported(JsonNode verdict, int count, boolean explanationRequired) {
        return supported(verdict, count)
                && (!explanationRequired || verdict.path("explanationSupported").asBoolean(false));
    }
}
