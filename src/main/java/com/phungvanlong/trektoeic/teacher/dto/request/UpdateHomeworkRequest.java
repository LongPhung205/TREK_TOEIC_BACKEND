package com.phungvanlong.trektoeic.teacher.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentStatus;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateHomeworkRequest {

    private Long curriculumId;

    private Integer sessionOrder;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 255, message = "{validation.size_max}")
    private String title;

    @NotNull(message = "{validation.not_null}")
    private AssignmentType assignmentType;

    private Long testId;

    private List<HomeworkTestPartRequest> testParts;

    private List<Long> questionIds;

    private List<HomeworkAttachmentRequest> attachments;

    @NotNull(message = "{validation.not_null}")
    private LocalDateTime dueDate;

    private Boolean allowLateSubmission;

    @Min(value = 1, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    private Integer maxScore;

    private String instructions;

    private AssignmentStatus status;
}
