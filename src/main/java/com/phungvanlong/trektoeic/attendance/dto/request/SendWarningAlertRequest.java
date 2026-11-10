package com.phungvanlong.trektoeic.attendance.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendWarningAlertRequest {

    @NotBlank(message = "Loại cảnh báo không được để trống")
    private String warningType;

    private String customMessage;

    @Builder.Default
    private Boolean sendEmail = true;

    @Builder.Default
    private Boolean sendInApp = true;
}

