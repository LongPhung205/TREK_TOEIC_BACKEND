package com.phungvanlong.trektoeic.live.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLiveAttendanceRequest {

    @NotNull(message = "{validation.not_null}")
    private Long participantId;

    @NotBlank(message = "{validation.not_blank}")
    private String status;

    private String note;
}
