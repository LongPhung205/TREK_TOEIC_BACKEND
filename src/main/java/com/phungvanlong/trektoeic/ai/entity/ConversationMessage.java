package com.phungvanlong.trektoeic.ai.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.io.Serializable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import com.fasterxml.jackson.databind.JsonNode;

@Entity
@Table(name = "rag_turn")
@IdClass(ConversationMessage.Key.class)
@Getter
@Setter
@NoArgsConstructor
public class ConversationMessage {
    @Id
    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Id
    @Column(name = "position", nullable = false)
    private long position;

    @Column(nullable = false, columnDefinition = "text")
    private String question;

    @Column(nullable = false, columnDefinition = "text")
    private String answer;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private JsonNode citations;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "source_context", columnDefinition = "jsonb")
    private JsonNode sourceContext;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "request_state", columnDefinition = "jsonb")
    private JsonNode requestState;

    @Data
    public static class Key implements Serializable {
        private UUID conversationId;
        private long position;
    }
}
