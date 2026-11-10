package com.phungvanlong.trektoeic.teacher.dto.request;

import com.phungvanlong.trektoeic.teacher.enums.AssignmentType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateHomeworkRequest {

    @NotNull(message = "Mã lớp học không được để trống")
    private Long classId;

    private Long curriculumId;

    private Integer sessionOrder;

    @NotBlank(message = "Tiêu đề bài tập không được để trống")
    @Size(max = 255, message = "Tiêu đề bài tập tối đa 255 ký tự")
    private String title;

    @NotNull(message = "Loại bài tập không được để trống")
    @Builder.Default
    private AssignmentType assignmentType = AssignmentType.TOEIC_PRACTICE;

    private Long testId;

    @NotNull(message = "Hạn nộp không được để trống")
    private LocalDateTime dueDate;

    @Builder.Default
    private Boolean allowLateSubmission = true;

    @NotNull(message = "Thang điểm không được để trống")
    @Min(value = 1, message = "Thang điểm tối thiểu là 1")
    @Max(value = 990, message = "Thang điểm tối đa là 990")
    @Builder.Default
    private Integer maxScore = 100;

    private String instructions;
}

