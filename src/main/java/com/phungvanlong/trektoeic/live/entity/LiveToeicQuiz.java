package com.phungvanlong.trektoeic.live.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Real-time TOEIC quiz session launched by teacher in classroom.
 */
@Entity
@Table(name = "live_toeic_quizzes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiveToeicQuiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "part_number", nullable = false)
    @Builder.Default
    private Short partNumber = 1;

    @Column(name = "question_text", columnDefinition = "TEXT")
    private String questionText;

    @Column(name = "audio_url", length = 500)
    private String audioUrl;

    @Column(name = "option_a")
    private String optionA;

    @Column(name = "option_b")
    private String optionB;

    @Column(name = "option_c")
    private String optionC;

    @Column(name = "option_d")
    private String optionD;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "correct_option", nullable = false, length = 1)
    @Builder.Default
    private String correctOption = "A";

    @Column(name = "quiz_status", nullable = false, length = 20)
    @Builder.Default
    private String quizStatus = "ACTIVE";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
