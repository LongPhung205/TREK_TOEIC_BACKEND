package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.teacher.enums.SubmissionStatus;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HomeworkSubmissionResponse {

    private Long id;
    private Long assignmentId;
    private String assignmentTitle;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private LocalDateTime submissionTime;
    private Double score;
    private Boolean isLate;
    private String submissionData;
    private String teacherFeedback;
    private Long gradedById;
    private String gradedByName;
    private LocalDateTime gradedAt;
    private SubmissionStatus status;
    private String statusDescription;
}

