package com.phungvanlong.trektoeic.attendance.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RejectAdjustmentRequest {

    @NotBlank(message = "Lý do từ chối không được để trống")
    @Size(max = 255, message = "Lý do từ chối tối đa 255 ký tự")
    private String adminResponseNote;
}
