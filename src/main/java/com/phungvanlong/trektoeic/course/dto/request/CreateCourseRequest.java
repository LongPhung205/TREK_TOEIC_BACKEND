package com.phungvanlong.trektoeic.course.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request payload for creating a new training course.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCourseRequest {

    @NotBlank(message = "Mã khóa học không được để trống")
    @Size(max = 50, message = "Mã khóa học tối đa 50 ký tự")
    private String courseCode;

    @NotBlank(message = "Tên khóa học không được để trống")
    @Size(max = 200, message = "Tên khóa học tối đa 200 ký tự")
    private String courseName;

    @NotNull(message = "Danh mục khóa học không được để trống")
    private Long categoryId;

    @NotNull(message = "Mục tiêu điểm số không được để trống")
    @Min(value = 0, message = "Điểm mục tiêu tối thiểu là 0")
    @Max(value = 990, message = "Điểm mục tiêu tối đa là 990")
    private Integer targetScore;

    @NotNull(message = "Thời lượng học (tuần) không được để trống")
    @Min(value = 1, message = "Thời lượng tối thiểu 1 tuần")
    private Integer durationWeeks;

    @NotNull(message = "Tổng số buổi học không được để trống")
    @Min(value = 1, message = "Tổng số buổi học tối thiểu 1 buổi")
    private Integer totalSessions;

    @NotNull(message = "Học phí gốc không được để trống")
    @DecimalMin(value = "0.0", inclusive = true, message = "Học phí gốc không được âm")
    private BigDecimal originalFee;

    @DecimalMin(value = "0.0", inclusive = true, message = "Học phí ưu đãi không được âm")
    private BigDecimal discountedFee;

    @Size(max = 255, message = "Đường dẫn ảnh banner tối đa 255 ký tự")
    private String bannerUrl;

    private String syllabus;
}

