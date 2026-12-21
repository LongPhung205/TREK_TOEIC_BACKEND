package com.phungvanlong.trektoeic.course.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassScheduleItemRequest;
import java.util.List;

/**
 * Request payload for scheduling and opening a new class.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateClassRequest {

    @NotNull(message = "{validation.not_null}")
    private Long courseId;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 50, message = "{validation.size_max}")
    private String classCode;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 150, message = "{validation.size_max}")
    private String className;

    @Size(max = 150, message = "{validation.size_max}")
    private String classNameEn;

    @NotNull(message = "{validation.not_null}")
    private LearningFormat learningFormat;

    @Size(max = 100, message = "{validation.size_max}")
    private String scheduleText;

    @Size(max = 255, message = "{validation.size_max}")
    private String roomOrLink;

    @Size(max = 500, message = "{validation.size_max}")
    private String bannerUrl;

    @NotNull(message = "{validation.not_null}")
    private LocalDate startDate;

    private LocalDate endDate;

    @NotNull(message = "{validation.not_null}")
    @Min(value = 1, message = "{validation.min_value}")
    private Integer maxStudents;

    private Long teacherId;

    private List<ClassScheduleItemRequest> schedules;
}
