package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.teacher.enums.EvaluationPeriod;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentEvaluationResponse {

    private Long id;
    private Long classId;
    private Long studentId;
    private String studentName;
    private Long teacherId;
    private String teacherName;
    private EvaluationPeriod evaluationPeriod;
    private String evaluationPeriodDescription;
    private String listeningAssessment;
    private String readingAssessment;
    private String attitudeAssessment;
    private String recommendedAction;
    private LocalDateTime evaluatedAt;
}

