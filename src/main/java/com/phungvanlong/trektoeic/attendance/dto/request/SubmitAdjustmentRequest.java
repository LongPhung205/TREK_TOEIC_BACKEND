package com.phungvanlong.trektoeic.attendance.dto.request;

import lombok.*;
import com.phungvanlong.trektoeic.attendance.enums.AdjustmentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitAdjustmentRequest {

    @NotNull(message = "{validation.not_null}")
    private Long attendanceId;

    @NotNull(message = "{validation.not_null}")
    private Long shiftId;

    @NotNull(message = "{validation.not_null}")
    private AdjustmentType adjustmentType;

    private LocalDateTime requestedCheckIn;
    private LocalDateTime requestedCheckOut;

    @NotBlank(message = "{validation.not_blank}")
    @Size(min = 10, max = 500, message = "{validation.size_between}")
    private String reason;

    private String proofImageUrl;
}
