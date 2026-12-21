package com.phungvanlong.trektoeic.course.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Response DTO for scheduled course class.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseClassResponse {

    private Long id;
    private Long courseId;
    private String courseName;
    private String courseNameEn;
    private BigDecimal originalFee;
    private BigDecimal discountedFee;
    private String courseBannerUrl;
    private String bannerUrl;
    private Long teacherId;
    private String teacherName;
    private String teacherAvatarUrl;
    private String teacherBio;
    private String classCode;
    private String className;
    private String classNameEn;
    private LearningFormat learningFormat;
    private String scheduleText;
    private String roomOrLink;
    private LocalDate startDate;
    private LocalDate firstSessionDate;
    private LocalDate endDate;
    private Integer maxStudents;
    private Integer currentStudents;
    private Integer remainingSeats;
    private ClassStatus status;
}

