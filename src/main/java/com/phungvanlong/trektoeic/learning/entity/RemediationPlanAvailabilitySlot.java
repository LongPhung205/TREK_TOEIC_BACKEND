package com.phungvanlong.trektoeic.learning.entity;

import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.DayOfWeek;
import java.time.LocalTime;

@Entity @Table(name = "remediation_plan_availability_slots") @Getter @Setter @NoArgsConstructor
public class RemediationPlanAvailabilitySlot extends BaseAuditEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "plan_id", nullable = false) private RemediationPlan plan;
    @Enumerated(EnumType.STRING) @Column(name = "day_of_week", nullable = false, length = 16) private DayOfWeek dayOfWeek;
    @Column(name = "start_time", nullable = false) private LocalTime startTime;
    @Column(name = "duration_minutes", nullable = false) private Integer durationMinutes;
}
