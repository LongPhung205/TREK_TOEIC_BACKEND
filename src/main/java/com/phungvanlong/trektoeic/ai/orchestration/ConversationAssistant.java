package com.phungvanlong.trektoeic.ai.orchestration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.phungvanlong.trektoeic.ai.context.ContextBuilder;
import com.phungvanlong.trektoeic.ai.exception.RagUnavailableException;
import com.phungvanlong.trektoeic.ai.generation.AnswerGenerator;
import com.phungvanlong.trektoeic.ai.generation.AnswerExplanation;
import com.phungvanlong.trektoeic.ai.generation.ConversationHistoryEntry;
import com.phungvanlong.trektoeic.ai.memory.ConversationMemoryService;
import com.phungvanlong.trektoeic.ai.memory.ConversationContextState;
import com.phungvanlong.trektoeic.ai.memory.ConversationContextStateTracker;
import com.phungvanlong.trektoeic.ai.memory.ContextResolutionStatus;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;
import com.phungvanlong.trektoeic.ai.retrieval.RetrievalService;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.UUID;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Instant;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class ConversationAssistant {
    private static final Logger log = LoggerFactory.getLogger(ConversationAssistant.class);
    private static final Pattern DOCUMENT_QUESTION = Pattern.compile(
            "(?iu)(?:(?=.*\\bets\\b)(?=.*\\btest\\s*\\d+\\b)"
                    + "|(?=.*\\b(?:test\\s*\\d+|part\\s*\\d+)\\b)"
                    + "(?=.*\\b(?:cau|question)\\s*#?\\s*\\d+\\b))");
    private static final Pattern OPTION_ANALYSIS = Pattern.compile(
            "(?iu)\\b(?:[a-d]\\b.{0,20}\\b(?:sai|dung|wrong|right|incorrect|correct)\\b|"
                    + "(?:why|tai sao|vi sao|giai thich|explain)\\b.{0,80}\\b(?:option\\s*)?[a-d]\\b)");
    private static final Pattern OPTION_MARKER = Pattern.compile("(?i)\\(([A-D])\\)");
    private static final Pattern OPTION_TEXT = Pattern.compile(
            "(?i)\\(([A-D])\\)\\s*([^()]+?)(?=\\s*\\([A-D]\\)|$)");
    public record Reply(String answer, List<VectorStore.Source> sources, UUID conversationId,
                        AnswerExplanation explanation, List<VectorStore.Hit> retrievedChunks) {}

    private final ConversationMemoryService memory;
    private final RetrievalService retrieval;
    private final AnswerGenerator generator;
    private final ClarificationGenerator clarification;
    private final ObjectMapper json;
    private final MeterRegistry metrics;

    public ConversationAssistant(ConversationMemoryService memory, RetrievalService retrieval,
                                 AnswerGenerator generator, ClarificationGenerator clarification,
                                 ObjectMapper json, MeterRegistry metrics) {
        this.memory = memory;
        this.retrieval = retrieval;
        this.generator = generator;
        this.clarification = clarification;
        this.json = json;
        this.metrics = metrics;
    }

    public Reply answer(long account, UUID id, String question, MetadataFilter filters) throws JsonProcessingException {
        var snapshot = memory.load(account, id);
        var plan = ConversationRequestRouter.route(question, snapshot.turns(), snapshot.contextState());
        var contextState = ConversationContextStateTracker.expireIfNeeded(
                ConversationContextStateTracker.update(snapshot.contextState(), question), Instant.now());
        ConversationContextStateTracker.setCurrentTargetOptions(contextState, plan.targetOptions());
        boolean requiresToeicEvidence = requiresToeicEvidence(question, plan);
        List<ConversationHistoryEntry> historyEntries = requiresToeicEvidence
                ? List.of() : buildHistory(snapshot.turns());
        while (!historyEntries.isEmpty() && json.writeValueAsString(historyEntries).length() > 4000) {
            historyEntries.remove(0);
        }
        String retrievalHistory = historyEntries.isEmpty() ? "[]" : json.writeValueAsString(historyEntries);
        metrics.counter("rag.conversation.route", "type", plan.type().name()).increment();
        metrics.counter("rag.conversation.intent", "intent", plan.intent().name()).increment();
        boolean generalIntent = false;
        List<VectorStore.Hit> retrieved;
        try {
            if (plan.type() == ConversationRequestRouter.Type.NEW_REQUEST) {
                var retrievalResult = retrieval.retrieveWithIntent(question, filters, retrievalHistory);
                retrieved = retrievalResult.chunks();
                generalIntent = retrievalResult.generalIntent();
            } else {
                retrieved = switch (plan.type()) {
                    case CONTEXT_FOLLOW_UP, CONTEXT_COMPARISON -> matchingContext(
                            plan, snapshot.turns(), contextState);
                    case CLARIFY_TEST, CLARIFY_CONTEXT -> List.of();
                    case CONTEXTUALIZED_REQUEST -> retrieveContextualized(plan, filters, contextState);
                    case RESOLVED_CLARIFICATION -> retrieval.retrieve(plan.resolvedQuestion(), filters, "[]");
                    case NEW_REQUEST -> throw new IllegalStateException("New requests use intent-aware retrieval");
                };
            }
            if (plan.type() == ConversationRequestRouter.Type.CONTEXT_FOLLOW_UP && retrieved.isEmpty()) {
                ContextResolutionStatus status = contextState.getActiveContext() == null
                        ? ContextResolutionStatus.NOT_FOUND
                        : parseResolutionStatus(contextState.getActiveContext().getResolutionStatus());
                if (status == ContextResolutionStatus.MATCHED) status = ContextResolutionStatus.INVALIDATED;
                ConversationContextStateTracker.markResolution(contextState, status);
                plan = ConversationRequestRouter.clarifyContext(question, plan.optionReference(), status);
            }
        } catch (RagUnavailableException ex) {
            if (requiresToeicEvidence) throw ex;
            log.warn("RAG retrieval unavailable; continuing with general chat");
            retrieved = List.of();
            generalIntent = true;
        }
        if (plan.type() == ConversationRequestRouter.Type.CONTEXT_FOLLOW_UP
                || plan.type() == ConversationRequestRouter.Type.CONTEXT_COMPARISON) {
            log.debug("RAG request routed to previous-turn context; retrieval skipped context={}",
                    plan.type() == ConversationRequestRouter.Type.CONTEXT_COMPARISON
                            ? plan.contextQuestionNumbers() : plan.targetOptions());
        } else if (plan.type() == ConversationRequestRouter.Type.CLARIFY_TEST) {
            log.debug("RAG request needs a test number; document retrieval skipped");
        } else {
            log.debug("RAG request routed to document retrieval");
        }
        var sources = generalIntent ? List.<VectorStore.Hit>of()
                : plan.type() == ConversationRequestRouter.Type.CONTEXT_COMPARISON
                        || plan.contextQuestionNumbers().size() > 1
                        ? ContextBuilder.bounded(retrieved) : ContextBuilder.best(retrieved);
        var displayedChunks = generalIntent ? List.<VectorStore.Hit>of() : ContextBuilder.bounded(retrieved);
        String generationQuestion = plan.type() == ConversationRequestRouter.Type.RESOLVED_CLARIFICATION
                || plan.type() == ConversationRequestRouter.Type.CONTEXTUALIZED_REQUEST
                ? plan.resolvedQuestion() : question;
        List<Integer> contextQuestions = plan.contextQuestionNumbers().isEmpty()
                ? ConversationRequestRouter.questionNumbers(question) : plan.contextQuestionNumbers();
        if (contextQuestions.isEmpty()) contextQuestions = contextState.getQuestionNumbers();
        contextState = enrichContextState(contextState, retrieved, contextQuestions);
        if (plan.optionReference().allOptions()) {
            List<String> sourceOptions = availableOptions(retrieved, contextQuestions);
            if (!sourceOptions.isEmpty()) plan = plan.withTargetOptions(sourceOptions);
        }
        var result = sources.isEmpty() ? Optional.<RagAssistant.Answer>empty()
                : generate(generationQuestion, historyEntries, sources, plan, contextState);
        boolean useGeneralChat = !requiresToeicEvidence && (generalIntent || result.isEmpty())
                && plan.type() != ConversationRequestRouter.Type.CLARIFY_TEST;
        if (useGeneralChat) {
            result = Optional.of(generator.generateGeneralStructured(question, historyEntries, contextState,
                    plan.intent()));
        }
        var answerPlan = plan;
        var answer = result.orElseGet(() -> new RagAssistant.Answer(
                answerPlan.type() == ConversationRequestRouter.Type.CLARIFY_TEST
                        ? clarification.askForTestNumber(answerPlan.resolvedQuestion() == null
                                ? question : answerPlan.resolvedQuestion())
                        : answerPlan.type() == ConversationRequestRouter.Type.CLARIFY_CONTEXT
                                ? "Bạn đang hỏi tiếp về nội dung nào? Mình chưa xác định được câu TOEIC hiện tại; hãy gửi lại mã đề, Part và số câu để mình trả lời chính xác."
                                : "Chưa đủ bằng chứng từ tài liệu TOEIC để trả lời.", List.of()));
        if (result.isPresent() && !useGeneralChat) {
            recordActiveContext(contextState, plan, answer, sources);
        }
        metrics.counter("rag.generation.outcome", "status",
                useGeneralChat ? "general_chat" : result.isPresent() ? "accepted"
                        : sources.isEmpty() ? "no_sources" : "rejected").increment();
        var reusableContext = result.isPresent() && !useGeneralChat ? sources : List.<VectorStore.Hit>of();
        var pendingRequest = plan.type() == ConversationRequestRouter.Type.CLARIFY_TEST
                ? new ConversationMemoryService.PendingRequest(
                        plan.resolvedQuestion() == null ? question : plan.resolvedQuestion(), plan.missingField())
                : null;
        return new Reply(answer.answer(), answer.sources(),
                memory.save(account, snapshot, question, answer, reusableContext, pendingRequest, contextState), answer.explanation(),
                displayedChunks);
    }

    private static List<ConversationHistoryEntry> buildHistory(List<ConversationMemoryService.Turn> turns) {
        List<ConversationHistoryEntry> entries = new ArrayList<>();
        List<ConversationMemoryService.Turn> priorTurns = new ArrayList<>();
        ConversationContextState state = new ConversationContextState();
        for (int index = 0; index < turns.size(); index++) {
            var turn = turns.get(index);
            var plan = ConversationRequestRouter.route(turn.question(), priorTurns, state);
            state = ConversationContextStateTracker.update(state, turn.question());
            var explicitQuestions = ConversationRequestRouter.questionNumbers(turn.question());
            Integer questionNumber = explicitQuestions.isEmpty()
                    ? state.getQuestionNumbers().isEmpty() ? null
                            : state.getQuestionNumbers().get(state.getQuestionNumbers().size() - 1)
                    : explicitQuestions.get(explicitQuestions.size() - 1);
            var reference = new ConversationHistoryEntry.QuestionReference(state.getExam(), state.getSeriesCode(),
                    state.getYear(), state.getTestNumber(), state.getPartNumber(), questionNumber);
            entries.add(new ConversationHistoryEntry(ContextBuilder.prefix(turn.question(), 650),
                    ContextBuilder.prefix(turn.answer(), 650), turn.position() > 0 ? turn.position() : index + 1L,
                    plan.intent().name(), reference));
            priorTurns.add(turn);
        }
        return entries;
    }

    private Optional<RagAssistant.Answer> generate(String question, List<ConversationHistoryEntry> history,
                                                   List<VectorStore.Hit> sources,
                                                   ConversationRequestRouter.Plan plan,
                                                   ConversationContextState contextState) {
        return metrics.timer("rag.generation.duration", "stage", "grounded")
                .record(() -> generator.generateStructured(question, history, sources, plan, contextState));
    }

    private List<VectorStore.Hit> matchingContext(ConversationRequestRouter.Plan plan,
                                                   List<ConversationMemoryService.Turn> turns,
                                                   ConversationContextState contextState) {
        if (plan.type() == ConversationRequestRouter.Type.CONTEXT_FOLLOW_UP
                && ConversationContextStateTracker.isUsable(contextState)) {
            return validateActiveSources(contextState);
        }
        if (plan.type() == ConversationRequestRouter.Type.CONTEXT_COMPARISON) {
            var requestedNumbers = new HashSet<>(plan.contextQuestionNumbers());
            var hits = new LinkedHashMap<Long, VectorStore.Hit>();
            for (var turn : turns) {
                if (ConversationRequestRouter.questionNumbers(turn.question()).stream().anyMatch(requestedNumbers::contains)) {
                    for (var hit : turn.sources()) hits.putIfAbsent(hit.source().chunkId(), hit);
                }
            }
            return List.copyOf(hits.values());
        }
        if (plan.contextTurnIndex() >= 0) return turns.get(plan.contextTurnIndex()).sources();
        for (int index = turns.size() - 1; index >= 0; index--) {
            if (!turns.get(index).sources().isEmpty()) return turns.get(index).sources();
        }
        return List.of();
    }

    private List<VectorStore.Hit> retrieveContextualized(ConversationRequestRouter.Plan plan,
                                                          MetadataFilter filters,
                                                          ConversationContextState contextState) {
        if (plan.contextQuestionNumbers().size() < 2) {
            return retrieval.retrieve(plan.resolvedQuestion(), filters, "[]");
        }
        var byChunk = new LinkedHashMap<Long, VectorStore.Hit>();
        for (Integer number : plan.contextQuestionNumbers()) {
            String scopedQuestion = ConversationContextStateTracker.contextualizeQuestion(
                    "Question " + number, contextState, null);
            List<VectorStore.Hit> found = retrieval.retrieve(scopedQuestion, filters, "[]");
            found.stream().filter(hit -> number.equals(hit.source().questionNumber())).forEach(hit ->
                    byChunk.putIfAbsent(hit.source().chunkId(), hit));
            found.forEach(hit -> byChunk.putIfAbsent(hit.source().chunkId(), hit));
        }
        return List.copyOf(byChunk.values());
    }

    private static List<String> availableOptions(List<VectorStore.Hit> sources, List<Integer> questionNumbers) {
        var matchingQuestions = sources.stream()
                .filter(hit -> hit.source().questionNumber() != null
                        && questionNumbers.contains(hit.source().questionNumber())).toList();
        var candidates = matchingQuestions.isEmpty() ? sources : matchingQuestions;
        var options = new LinkedHashSet<String>();
        for (VectorStore.Hit hit : candidates) {
            var matcher = OPTION_MARKER.matcher(hit.text());
            while (matcher.find()) options.add(matcher.group(1).toUpperCase(Locale.ROOT));
        }
        return List.copyOf(options);
    }

    private static ConversationContextState enrichContextState(ConversationContextState state,
                                                                List<VectorStore.Hit> sources,
                                                                List<Integer> questionNumbers) {
        for (Integer number : questionNumbers) {
            var metadata = sources.stream().map(VectorStore.Hit::source)
                    .filter(source -> number.equals(source.questionNumber()))
                    .filter(source -> source.partNumber() != null).findFirst().orElse(null);
            if (metadata != null) {
                if (state.getPartNumber() == null) state.setPartNumber(metadata.partNumber());
                if (state.getExam() == null) state.setExam(metadata.exam());
                if (state.getYear() == null) state.setYear(metadata.year());
                if (state.getTestNumber() == null) state.setTestNumber(metadata.testNumber());
                if (state.getPartNumber() != null) state.setTopic("TOEIC_PART_" + state.getPartNumber());
                break;
            }
        }
        ConversationContextStateTracker.syncActiveQuestionReference(state);
        return state;
    }

    private static void recordActiveContext(ConversationContextState state,
                                            ConversationRequestRouter.Plan plan,
                                            RagAssistant.Answer answer,
                                            List<VectorStore.Hit> sources) {
        ConversationContextStateTracker.syncActiveQuestionReference(state);
        var active = state.getActiveContext();
        String correctAnswer = answer.explanation() == null ? null : answer.explanation().correctAnswer();
        if (correctAnswer == null || correctAnswer.isBlank()) {
            correctAnswer = answerKeyFromSource(answer.answer());
        }
        if (correctAnswer == null) {
            correctAnswer = sources.stream().map(VectorStore.Hit::text)
                    .map(ConversationAssistant::answerKeyFromSource).filter(Objects::nonNull)
                    .findFirst().orElse(null);
        }
        if (correctAnswer != null && correctAnswer.matches("(?i)[A-D]")) {
            active.setCorrectAnswer(correctAnswer.toUpperCase(Locale.ROOT));
        }
        var discussed = new LinkedHashSet<>(active.getDiscussedOptions() == null
                ? List.<String>of() : active.getDiscussedOptions());
        discussed.addAll(plan.targetOptions());
        discussed.addAll(plan.optionReference().optionLetters());
        if (active.getCorrectAnswer() != null) discussed.add(active.getCorrectAnswer());
        active.setDiscussedOptions(discussed.stream().filter(option -> option.matches("(?i)[A-D]"))
                .map(option -> option.toUpperCase(Locale.ROOT)).limit(4).toList());
        active.setCurrentTargetOptions(plan.targetOptions());
        var matchingSources = sources.stream().filter(hit -> matchesActiveQuestion(hit.source(),
                active.getQuestionReference())).toList();
        var sourceHashes = new LinkedHashMap<Long, String>();
        matchingSources.stream().limit(20).forEach(hit -> sourceHashes.put(hit.source().chunkId(), sha256(hit.text())));
        active.setSourceChunkIds(new ArrayList<>(sourceHashes.keySet()));
        active.setSourceContentHashes(sourceHashes);
        var verifiedFacts = new LinkedHashMap<String, ConversationContextState.VerifiedFact>();
        for (var hit : matchingSources) {
            Matcher optionMatcher = OPTION_TEXT.matcher(hit.text());
            while (optionMatcher.find()) {
                String option = optionMatcher.group(1).toUpperCase(Locale.ROOT);
                var fact = new ConversationContextState.VerifiedFact();
                fact.setOptionText(optionMatcher.group(2).strip());
                fact.setKeyStatus(option.equalsIgnoreCase(active.getCorrectAnswer()) ? "KEYED" : "NOT_KEYED");
                verifiedFacts.putIfAbsent(option, fact);
            }
        }
        active.setVerifiedFacts(verifiedFacts);
        if (!active.getSourceChunkIds().isEmpty()) {
            if (active.getContextId() == null) active.setContextId(UUID.randomUUID().toString());
            if (active.getCreatedAt() == null) active.setCreatedAt(Instant.now());
            active.setUpdatedAt(Instant.now());
            active.setStatus("ACTIVE");
            active.setResolutionStatus(ContextResolutionStatus.MATCHED.name());
        } else {
            active.setStatus("INVALIDATED");
            active.setResolutionStatus(ContextResolutionStatus.NOT_FOUND.name());
        }
        state.setActiveContext(active);
    }

    private List<VectorStore.Hit> validateActiveSources(ConversationContextState state) {
        var active = state.getActiveContext();
        var sourceIds = active.getSourceChunkIds() == null ? List.<Long>of() : active.getSourceChunkIds();
        List<VectorStore.Hit> hits = retrieval.retrieveByChunkIds(sourceIds);
        long distinctIds = sourceIds.stream().filter(Objects::nonNull).distinct().count();
        if (hits.isEmpty() || hits.size() != distinctIds) {
            ConversationContextStateTracker.markResolution(state, ContextResolutionStatus.INVALIDATED);
            return List.of();
        }
        var hashes = active.getSourceContentHashes();
        for (var hit : hits) {
            if (!matchesActiveQuestion(hit.source(), active.getQuestionReference())) {
                ConversationContextStateTracker.markResolution(state, ContextResolutionStatus.INVALIDATED);
                return List.of();
            }
            String expectedHash = hashes == null ? null : hashes.get(hit.source().chunkId());
            if (expectedHash != null && !expectedHash.equals(sha256(hit.text()))) {
                ConversationContextStateTracker.markResolution(state, ContextResolutionStatus.INVALIDATED);
                return List.of();
            }
        }
        ConversationContextStateTracker.markResolution(state, ContextResolutionStatus.MATCHED);
        return List.copyOf(hits);
    }

    private static boolean matchesActiveQuestion(VectorStore.Source source,
                                                 ConversationContextState.QuestionReference reference) {
        if (source == null || reference == null || reference.getQuestionNumber() == null
                || !reference.getQuestionNumber().equals(source.questionNumber())) return false;
        return matchesIfKnown(reference.getExam(), source.exam())
                && matchesIfKnown(reference.getSeriesCode(), source.document())
                && matchesIfKnown(reference.getYear(), source.year())
                && matchesIfKnown(reference.getTestNumber(), source.testNumber())
                && matchesIfKnown(reference.getPartNumber(), source.partNumber());
    }

    private static boolean matchesIfKnown(Object expected, Object actual) {
        if (expected == null) return true;
        if (actual == null) return false;
        if (expected instanceof String expectedText && actual instanceof String actualText) {
            return actualText.toLowerCase(Locale.ROOT).contains(expectedText.toLowerCase(Locale.ROOT));
        }
        return expected.equals(actual);
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    private static ContextResolutionStatus parseResolutionStatus(String value) {
        try {
            return value == null ? ContextResolutionStatus.NOT_FOUND : ContextResolutionStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return ContextResolutionStatus.NOT_FOUND;
        }
    }

    private static String answerKeyFromSource(String source) {
        String normalized = Normalizer.normalize(source, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
        var matcher = Pattern.compile(
                "\\b(?:answer\\s*key|correct\\s*answer|answer|dap\\s*an(?:\\s*dung)?)"
                        + "\\s*(?:(?:is|la)\\s*)?[:#-]?\\s*\\(?([a-d])\\)?\\b").matcher(normalized);
        return matcher.find() ? matcher.group(1).toUpperCase(Locale.ROOT) : null;
    }

    private static boolean requiresToeicEvidence(String question, ConversationRequestRouter.Plan plan) {
        String normalized = Normalizer.normalize(question, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
        return plan.type() != ConversationRequestRouter.Type.NEW_REQUEST
                || !plan.targetOptions().isEmpty()
                  || !plan.optionReference().options().isEmpty()
                  || !plan.optionReference().requestedActions().isEmpty()
                || DOCUMENT_QUESTION.matcher(normalized).find()
                || OPTION_ANALYSIS.matcher(normalized).find();
    }
}
