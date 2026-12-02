package com.phungvanlong.trektoeic.student.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RejectTransferRequest {
    @NotBlank(message = "{validation.not_blank}")
    private String rejectionNote;
}
