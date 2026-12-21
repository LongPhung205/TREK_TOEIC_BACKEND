package com.phungvanlong.trektoeic.ai.memory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.ai.entity.Conversation;
import com.phungvanlong.trektoeic.ai.entity.ConversationMessage;
import com.phungvanlong.trektoeic.ai.orchestration.RagAssistant;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.fasterxml.jackson.core.type.TypeReference;
import com.phungvanlong.trektoeic.ai.repository.ConversationRepository;
import com.phungvanlong.trektoeic.ai.repository.MessageRepository;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class ConversationMemoryService {
    public record PendingRequest(String originalQuestion, String missingField) {}
    public record Turn(String question, String answer, List<VectorStore.Hit> sources, PendingRequest pendingRequest,
                       long position) {
        public Turn {
            sources = sources == null ? List.of() : List.copyOf(sources);
        }

        public Turn(String question, String answer, List<VectorStore.Hit> sources, PendingRequest pendingRequest) {
            this(question, answer, sources, pendingRequest, 0);
        }
    }
    public record Snapshot(UUID id, long version, List<Turn> turns, ConversationContextState contextState) {}

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final ObjectMapper json;

    public ConversationMemoryService(ConversationRepository conversations, MessageRepository messages,
                                     ObjectMapper json) {
        this.conversations = conversations;
        this.messages = messages;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public Snapshot load(long owner, UUID id) {
        if (id == null) return new Snapshot(null, 0, List.of(), new ConversationContextState());
        Conversation conversation = conversations.findByIdAndAccountIdAndExpiresAtAfter(id, owner, Instant.now())
                .orElseThrow(ConversationMemoryService::missing);
        List<ConversationMessage> recent = new ArrayList<>(
                messages.findTop6ByConversationIdOrderByPositionDesc(id));
        Collections.reverse(recent);
        List<Turn> turns = recent.stream().map(message -> new Turn(message.getQuestion(), message.getAnswer(),
                message.getSourceContext() == null ? List.of()
                        : json.convertValue(message.getSourceContext(),
                                new TypeReference<List<VectorStore.Hit>>() {}),
                message.getRequestState() == null ? null
                        : json.convertValue(message.getRequestState(), PendingRequest.class),
                message.getPosition())).toList();
        ConversationContextState persistedState = conversation.getContextState() == null ? null
                : json.convertValue(conversation.getContextState(), ConversationContextState.class);
        ConversationContextState contextState = ConversationContextStateTracker.rebuild(persistedState, turns);
        return new Snapshot(id, conversation.getVersion(), turns, contextState);
    }

    @Transactional
    public UUID save(long owner, Snapshot snapshot, String question, RagAssistant.Answer answer,
                     List<VectorStore.Hit> sourceContext, PendingRequest pendingRequest,
                     ConversationContextState contextState) {
        Instant now = Instant.now();
        Conversation conversation;
        UUID id = snapshot.id();
        if (id == null) {
            id = UUID.randomUUID();
            conversation = new Conversation();
            conversation.setId(id);
            conversation.setAccountId(owner);
            conversation.setUpdatedAt(now);
            conversation.setExpiresAt(now.plusSeconds(30L * 24 * 60 * 60));
            conversation.setContextState(json.valueToTree(contextState));
            conversations.saveAndFlush(conversation);
            // Set changed timestamps after the initial flush so the first persisted turn has version 1.
            conversation.setUpdatedAt(Instant.now());
            conversation.setExpiresAt(Instant.now().plusSeconds(30L * 24 * 60 * 60));
            conversations.flush();
        } else {
            conversation = conversations.findForUpdate(id, owner, now)
                    .orElseThrow(ConversationMemoryService::missing);
            if (conversation.getVersion() != snapshot.version()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Conversation changed. Retry your question.");
            }
            conversation.setUpdatedAt(now);
            conversation.setExpiresAt(now.plusSeconds(30L * 24 * 60 * 60));
            conversation.setContextState(json.valueToTree(contextState));
            conversations.flush();
        }

        ConversationMessage message = new ConversationMessage();
        message.setConversationId(id);
        message.setPosition(snapshot.version() + 1);
        message.setQuestion(question);
        message.setAnswer(answer.answer());
        message.setCitations(json.valueToTree(answer.sources()));
        message.setSourceContext(json.valueToTree(sourceContext));
        message.setRequestState(pendingRequest == null ? null : json.valueToTree(pendingRequest));
        messages.save(message);
        return id;
    }

    @Transactional
    public void delete(long owner, UUID id) {
        Conversation conversation = conversations.findByIdAndAccountIdAndExpiresAtAfter(id, owner, Instant.now())
                .orElseThrow(ConversationMemoryService::missing);
        conversations.delete(conversation);
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public void purgeExpired() {
        List<Conversation> expired = conversations.findByExpiresAtLessThanEqualOrderByExpiresAt(
                Instant.now(), PageRequest.of(0, 500));
        while (!expired.isEmpty()) {
            List<UUID> ids = expired.stream().map(Conversation::getId).toList();
            messages.deleteByConversationIds(ids);
            conversations.deleteAllInBatch(expired);
            expired = conversations.findByExpiresAtLessThanEqualOrderByExpiresAt(
                    Instant.now(), PageRequest.of(0, 500));
        }
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found");
    }
}
