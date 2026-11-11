package com.phungvanlong.trektoeic.live.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLiveAttendanceRequest {

    @NotNull(message = "Participant ID is required")
    private Long participantId;

    @NotBlank(message = "Attendance status is required")
    private String status;

    private String note;
}
