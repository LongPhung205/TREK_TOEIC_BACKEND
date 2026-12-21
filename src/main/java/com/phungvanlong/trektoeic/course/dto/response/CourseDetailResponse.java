package com.phungvanlong.trektoeic.course.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.course.enums.CourseStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Detailed course profile response DTO with syllabus and scheduled classes (DK02).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseDetailResponse {

    private Long id;
    private String courseCode;
    private String courseName;
    private String courseNameEn;
    private Long categoryId;
    private String categoryName;
    private String categoryNameEn;
    private Integer targetScore;
    private Integer durationWeeks;
    private Integer totalSessions;
    private BigDecimal originalFee;
    private BigDecimal discountedFee;
    private String bannerUrl;
    private String syllabus;
    private CourseStatus status;

    @Builder.Default
    private List<CourseClassResponse> classes = new ArrayList<>();
}

