package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherClassSummaryResponse {

    private Long classId;
    private String classCode;
    private String className;
    private String courseTitle;
    private Integer targetScore;
    private LearningFormat learningFormat;
    private String classroomName;
    private String roomOrLink;
    private String bannerUrl;
    private Integer currentStudents;
    private Integer maxStudents;
    private Double capacityRatePercent;
    private Integer completedSessions;
    private Integer totalSessions;
    private Double progressPercent;
    private LocalDate startDate;
    private LocalDate endDate;
    private ClassStatus status;
    private String scheduleText;
}
