package com.phungvanlong.trektoeic.course.entity;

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
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.course.enums.CourseStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Detailed training course entity in TOEIC center catalog.
 */
@Entity
@Table(name = "course")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Course extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private CourseCategory category;

    @Column(name = "course_code", nullable = false, unique = true, length = 50)
    private String courseCode;

    @Column(name = "course_name", nullable = false, length = 200)
    private String courseName;

    @Column(name = "course_name_en", length = 200)
    private String courseNameEn;

    @Column(name = "target_score", nullable = false)
    private Integer targetScore;

    @Column(name = "duration_weeks", nullable = false)
    private Integer durationWeeks;

    @Column(name = "total_sessions", nullable = false)
    private Integer totalSessions;

    @Column(name = "original_fee", nullable = false, precision = 15, scale = 2)
    private BigDecimal originalFee;

    @Column(name = "discounted_fee", precision = 15, scale = 2)
    private BigDecimal discountedFee;

    @Column(name = "banner_url", length = 255)
    private String bannerUrl;

    @Column(name = "syllabus", columnDefinition = "TEXT")
    private String syllabus;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private CourseStatus status = CourseStatus.ACTIVE;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<CourseClass> classes = new ArrayList<>();
}

