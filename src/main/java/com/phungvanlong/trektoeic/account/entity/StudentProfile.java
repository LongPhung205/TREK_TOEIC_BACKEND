package com.phungvanlong.trektoeic.account.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_profile")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "placement_score")
    private Integer placementScore;

    @Column(name = "target_score")
    private Integer targetScore;

    @Column(name = "current_level", length = 50)
    private String currentLevel;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

