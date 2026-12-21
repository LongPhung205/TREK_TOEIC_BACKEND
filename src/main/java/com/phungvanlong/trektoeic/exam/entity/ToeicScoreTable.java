package com.phungvanlong.trektoeic.exam.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.exam.enums.ScoreSection;

/**
 * Standard ETS TOEIC score conversion lookup table.
 */
@Entity
@Table(name = "toeic_score_table")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ToeicScoreTable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "section", nullable = false, length = 10)
    private ScoreSection section;

    @Column(name = "correct_count", nullable = false)
    private Integer correctCount;

    @Column(name = "scaled_score", nullable = false)
    private Integer scaledScore;
}
