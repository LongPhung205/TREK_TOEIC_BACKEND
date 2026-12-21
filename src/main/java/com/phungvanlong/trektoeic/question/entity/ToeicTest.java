package com.phungvanlong.trektoeic.question.entity;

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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * TOEIC Test definition.
 */
@Entity
@Table(name = "tests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ToeicTest extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "test_code", unique = true, nullable = false, length = 100)
    private String testCode;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "title_vi")
    private String titleVi;

    @Enumerated(EnumType.STRING)
    @Column(name = "test_type", nullable = false, length = 30)
    @Builder.Default
    private TestType testType = TestType.FULL_TEST;

    @Column(name = "target_part")
    private Short targetPart;

    @Column(name = "total_questions", nullable = false)
    @Builder.Default
    private Short totalQuestions = 200;

    @Column(name = "duration_minutes", nullable = false)
    @Builder.Default
    private Short durationMinutes = 120;

    @Column(name = "target_score")
    private Short targetScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private TestStatus status = TestStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private Account createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private Account approvedBy;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "series", length = 100)
    private String series;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "series_id")
    private TestSeries testSeries;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "test_number")
    private Short testNumber;

    @Column(name = "audio_full_url", length = 500)
    private String audioFullUrl;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @OneToMany(mappedBy = "test", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    @Builder.Default
    private List<TestQuestion> testQuestions = new ArrayList<>();

    public String getEffectiveImageUrl() {
        if (imageUrl != null && !imageUrl.isBlank()) {
            return imageUrl;
        }
        if (testSeries != null && testSeries.getImageUrl() != null && !testSeries.getImageUrl().isBlank()) {
            return testSeries.getImageUrl();
        }
        return null;
    }
}
