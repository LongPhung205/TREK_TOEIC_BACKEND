package com.phungvanlong.trektoeic.teacher.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.teacher.enums.EvaluationPeriod;

import java.time.LocalDateTime;

/**
 * Periodic evaluation and improvement recommendation given by teacher to student.
 */
@Entity
@Table(name = "student_evaluations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentEvaluation extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id", nullable = false)
    private CourseClass courseClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Account student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Account teacher;

    @Enumerated(EnumType.STRING)
    @Column(name = "evaluation_period", nullable = false, length = 30)
    @Builder.Default
    private EvaluationPeriod evaluationPeriod = EvaluationPeriod.MID_TERM;

    @Column(name = "listening_assessment", nullable = false, columnDefinition = "TEXT")
    private String listeningAssessment;

    @Column(name = "reading_assessment", nullable = false, columnDefinition = "TEXT")
    private String readingAssessment;

    @Column(name = "attitude_assessment", nullable = false, columnDefinition = "TEXT")
    private String attitudeAssessment;

    @Column(name = "recommended_action", nullable = false, columnDefinition = "TEXT")
    private String recommendedAction;

    @Column(name = "evaluated_at", nullable = false)
    @Builder.Default
    private LocalDateTime evaluatedAt = LocalDateTime.now();
}

