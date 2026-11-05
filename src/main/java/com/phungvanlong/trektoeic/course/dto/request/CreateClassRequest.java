package com.phungvanlong.trektoeic.course.dto.request;

import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Request payload for scheduling and opening a new class.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateClassRequest {

    @NotNull(message = "ID khóa học không được để trống")
    private Long courseId;

    @NotBlank(message = "Mã lớp học không được để trống")
    @Size(max = 50, message = "Mã lớp học tối đa 50 ký tự")
    private String classCode;

    @NotBlank(message = "Tên lớp học không được để trống")
    @Size(max = 150, message = "Tên lớp học tối đa 150 ký tự")
    private String className;

    @NotNull(message = "Hình thức đào tạo không được để trống")
    private LearningFormat learningFormat;

    @NotBlank(message = "Lịch học không được để trống")
    @Size(max = 100, message = "Lịch học tối đa 100 ký tự")
    private String scheduleText;

    @Size(max = 255, message = "Phòng học hoặc link học tối đa 255 ký tự")
    private String roomOrLink;

    @NotNull(message = "Ngày khai giảng không được để trống")
    private LocalDate startDate;

    @NotNull(message = "Ngày kết thúc không được để trống")
    private LocalDate endDate;

    @NotNull(message = "Sĩ số tối đa không được để trống")
    @Min(value = 1, message = "Sĩ số tối đa phải ít nhất 1 học viên")
    private Integer maxStudents;

    private Long teacherId;
}
