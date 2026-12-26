package com.phungvanlong.trektoeic.learning.entity;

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
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;

@Entity
@Table(name = "remediation_plan_days")
@Getter
@Setter
@NoArgsConstructor
public class RemediationPlanDay extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private RemediationPlan plan;

    @Column(name = "day_number", nullable = false)
    private Integer dayNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_type", nullable = false, length = 20)
    private RemediationPlanDayType dayType;

    @Column(name = "focus_part_number")
    private Short focusPartNumber;

    @Column(name = "focus_question_type", length = 150)
    private String focusQuestionType;

    @Column(name = "focus_topic_tag", length = 100)
    private String focusTopicTag;

    @Column(name = "focus_label", nullable = false, length = 300)
    private String focusLabel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id")
    private ExamAttempt attempt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RemediationPlanDayStatus status = RemediationPlanDayStatus.PLANNED;

    @Column(name = "answered_count", nullable = false)
    private Integer answeredCount = 0;

    @Column(name = "correct_count", nullable = false)
    private Integer correctCount = 0;

    @Column(name = "is_mastered", nullable = false)
    private boolean mastered;

    @Column(name = "scheduled_start_at")
    private LocalDateTime scheduledStartAt;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;
}
