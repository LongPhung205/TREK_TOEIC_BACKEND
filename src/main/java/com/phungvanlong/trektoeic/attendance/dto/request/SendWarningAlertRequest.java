package com.phungvanlong.trektoeic.attendance.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendWarningAlertRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String warningType;

    private String customMessage;

    @Builder.Default
    private Boolean sendEmail = true;

    @Builder.Default
    private Boolean sendInApp = true;
}

