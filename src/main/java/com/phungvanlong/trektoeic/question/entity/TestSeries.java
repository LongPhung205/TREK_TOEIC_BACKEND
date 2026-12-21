package com.phungvanlong.trektoeic.question.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Entity đại diện cho một Bộ Đề Thi (Test Series / Exam Set), ví dụ: ETS 2024, Hacker 2.
 * Mỗi bộ đề chứa một danh sách các bài test con và có ảnh bìa chung (image_url).
 */
@Entity
@Table(name = "test_series")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TestSeries extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "series_code", unique = true, nullable = false, length = 100)
    private String seriesCode;

    @Column(name = "series_name", unique = true, nullable = false)
    private String seriesName;

    @Column(name = "category", nullable = false, length = 50)
    @Builder.Default
    private String category = "ETS";

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "target_year")
    private Integer targetYear;

    @OneToMany(mappedBy = "testSeries", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ToeicTest> tests = new ArrayList<>();
}
