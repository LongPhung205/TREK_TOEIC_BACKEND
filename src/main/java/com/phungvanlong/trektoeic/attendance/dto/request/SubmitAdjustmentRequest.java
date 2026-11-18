package com.phungvanlong.trektoeic.attendance.dto.request;

import com.phungvanlong.trektoeic.attendance.enums.AdjustmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitAdjustmentRequest {

    @NotNull(message = "Mã bản ghi chấm công không được để trống")
    private Long attendanceId;

    @NotNull(message = "Mã ca dạy không được để trống")
    private Long shiftId;

    @NotNull(message = "Loại yêu cầu giải trình không được để trống")
    private AdjustmentType adjustmentType;

    private LocalDateTime requestedCheckIn;
    private LocalDateTime requestedCheckOut;

    @NotBlank(message = "Lý do giải trình không được để trống")
    @Size(min = 10, max = 500, message = "Lý do giải trình phải từ 10 đến 500 ký tự")
    private String reason;

    private String proofImageUrl;
}
