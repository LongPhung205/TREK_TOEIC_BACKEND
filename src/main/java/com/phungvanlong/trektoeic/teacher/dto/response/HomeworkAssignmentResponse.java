package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.teacher.dto.request.HomeworkTestPartRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.HomeworkAttachmentRequest;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentStatus;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentType;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HomeworkAssignmentResponse {

    private Long id;
    private Long classId;
    private String classCode;
    private Long teacherId;
    private String teacherName;
    private Long curriculumId;
    private Integer sessionOrder;
    private String title;
    private AssignmentType assignmentType;
    private String assignmentTypeDescription;
    private Long testId;
    private List<HomeworkTestPartRequest> testParts;
    private List<Long> questionIds;
    private List<HomeworkAttachmentRequest> attachments;
    private LocalDateTime dueDate;
    private Boolean allowLateSubmission;
    private Integer maxScore;
    private String instructions;
    private AssignmentStatus status;
    private String statusDescription;
    private Long totalSubmissions;
    private Long totalGraded;
    private LocalDateTime createdAt;
}
