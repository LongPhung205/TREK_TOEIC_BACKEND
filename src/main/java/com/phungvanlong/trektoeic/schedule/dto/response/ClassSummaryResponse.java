package com.phungvanlong.trektoeic.schedule.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassSummaryResponse {

    private Long id;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private String courseNameEn;
    private String classCode;
    private String className;
    private String classNameEn;
    private LearningFormat learningFormat;
    private String scheduleText;
    private String roomOrLink;
    private String bannerUrl;
    private LocalDate startDate;
    private LocalDate firstSessionDate;
    private LocalDate endDate;
    private int maxStudents;
    private int currentStudents;
    private int remainingSeats;
    private double occupancyRate;
    private ClassStatus status;
    private Long teacherId;
    private String teacherName;
    private int completedSessions;
    private int totalSessions;
    private List<ClassScheduleResponse> schedules;
}
