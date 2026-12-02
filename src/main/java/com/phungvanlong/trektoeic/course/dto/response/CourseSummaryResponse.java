package com.phungvanlong.trektoeic.course.dto.response;

import com.phungvanlong.trektoeic.course.enums.CourseStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * Summary card response DTO for Course Catalog (DK01).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseSummaryResponse {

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
    private CourseStatus status;
    private int openClassesCount;
    private List<CourseClassResponse> classes;
}

