package com.phungvanlong.trektoeic.learning.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "remediation_plans")
@Getter
@Setter
@NoArgsConstructor
public class RemediationPlan extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "baseline_attempt_id", nullable = false)
    private ExamAttempt baselineAttempt;

    @Column(name = "target_days", nullable = false)
    private Integer targetDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RemediationPlanStatus status = RemediationPlanStatus.ACTIVE;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayNumber ASC")
    private List<RemediationPlanDay> days = new ArrayList<>();
}
