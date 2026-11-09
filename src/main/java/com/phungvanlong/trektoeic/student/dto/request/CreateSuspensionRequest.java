package com.phungvanlong.trektoeic.student.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSuspensionRequest {
    @NotNull(message = "ID học viên không được để trống")
    private Long studentAccountId;

    @NotNull(message = "ID lớp học không được để trống")
    private Long classId;

    @NotNull(message = "Lý do bảo lưu không được để trống")
    private String reason;

    @Min(value = 1, message = "Thời hạn bảo lưu tối thiểu 1 tháng")
    @Max(value = 6, message = "Thời hạn bảo lưu tối đa 6 tháng")
    @Builder.Default
    private Integer months = 6;
}
