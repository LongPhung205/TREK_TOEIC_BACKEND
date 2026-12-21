package com.phungvanlong.trektoeic.teacher.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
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
public class CreateHomeworkRequest {

    @NotNull(message = "{validation.not_null}")
    private Long classId;

    private Long curriculumId;

    private Integer sessionOrder;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 255, message = "{validation.size_max}")
    private String title;

    @NotNull(message = "{validation.not_null}")
    @Builder.Default
    private AssignmentType assignmentType = AssignmentType.TOEIC_PRACTICE;

    private Long testId;

    private List<HomeworkTestPartRequest> testParts;

    private List<Long> questionIds;

    private List<HomeworkAttachmentRequest> attachments;

    @NotNull(message = "{validation.not_null}")
    private LocalDateTime dueDate;

    @Builder.Default
    private Boolean allowLateSubmission = true;

    @NotNull(message = "{validation.not_null}")
    @Min(value = 1, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    @Builder.Default
    private Integer maxScore = 100;

    private String instructions;
}
