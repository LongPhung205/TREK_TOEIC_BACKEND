package com.phungvanlong.trektoeic.consultation.entity;

import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "consultation_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConsultationRequest extends BaseAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(name = "social_link", length = 500)
    private String socialLink;

    @Column(length = 200)
    private String school;

    @Column(nullable = false, length = 30)
    private String purpose;

    @Column(name = "current_level", nullable = false, length = 30)
    private String currentLevel;

    @Column(name = "target_score", nullable = false, length = 30)
    private String targetScore;

    @Column(name = "track_type", nullable = false, length = 30)
    private String trackType;

    @Column(name = "contact_time", nullable = false, length = 30)
    private String contactTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ConsultationStatus status = ConsultationStatus.PENDING;

    @Column(name = "admin_note", columnDefinition = "TEXT")
    private String adminNote;
}
