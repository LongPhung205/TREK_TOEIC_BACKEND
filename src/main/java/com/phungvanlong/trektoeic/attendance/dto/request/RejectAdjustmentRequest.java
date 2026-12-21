package com.phungvanlong.trektoeic.attendance.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RejectAdjustmentRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 255, message = "{validation.size_max}")
    private String adminResponseNote;
}
