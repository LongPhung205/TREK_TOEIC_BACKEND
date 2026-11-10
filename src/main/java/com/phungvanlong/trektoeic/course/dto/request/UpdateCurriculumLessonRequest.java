package com.phungvanlong.trektoeic.course.dto.request;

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

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateCurriculumLessonRequest {

    @NotNull(message = "Số thứ tự buổi học không được để trống")
    @Min(value = 1, message = "Buổi học bắt đầu từ 1")
    @Max(value = 100, message = "Số buổi học không vượt quá 100")
    private Integer sessionOrder;

    @NotBlank(message = "Tiêu đề bài học không được để trống")
    @Size(max = 255, message = "Tiêu đề bài học tối đa 255 ký tự")
    private String lessonTitle;

    @NotBlank(message = "Kỹ năng trọng tâm không được để trống")
    @Size(max = 100, message = "Kỹ năng trọng tâm tối đa 100 ký tự")
    private String targetSkills;

    private String lessonContent;

    @Size(max = 500, message = "URL tài liệu tối đa 500 ký tự")
    private String materialsUrl;

    @Size(max = 500, message = "URL audio tối đa 500 ký tự")
    private String audioMaterialsUrl;
}

