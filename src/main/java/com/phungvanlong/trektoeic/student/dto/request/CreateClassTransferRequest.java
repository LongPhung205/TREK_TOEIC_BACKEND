package com.phungvanlong.trektoeic.student.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateClassTransferRequest {
    @NotNull(message = "{validation.not_null}")
    private Long studentAccountId;

    @NotNull(message = "{validation.not_null}")
    private Long fromClassId;

    @NotNull(message = "{validation.not_null}")
    private Long toClassId;

    @NotNull(message = "{validation.not_null}")
    private String requestReason;
}
