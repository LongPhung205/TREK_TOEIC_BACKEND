package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;

import java.time.LocalDate;

/**
 * Class capacity overview item for Admin Dashboard alerts and occupancy analytics.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminClassCapacityResponse {

    private Long id;
    private String classCode;
    private String className;
    private String classNameEn;
    private String courseName;
    private String courseNameEn;
    private String courseBannerUrl;
    private Long teacherId;
    private String teacherName;
    private LearningFormat learningFormat;
    private String scheduleText;
    private String roomOrLink;
    private LocalDate startDate;
    private LocalDate endDate;
    private int maxStudents;
    private int currentStudents;
    private int remainingSeats;
    private ClassStatus status;
    private double occupancyRate;
}

