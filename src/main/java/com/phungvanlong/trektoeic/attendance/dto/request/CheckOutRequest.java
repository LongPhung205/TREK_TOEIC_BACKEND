package com.phungvanlong.trektoeic.attendance.dto.request;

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
public class CheckOutRequest {

    @NotNull(message = "{validation.not_null}")
    private Long shiftId;

    @NotNull(message = "{validation.not_null}")
    private Double latitude;

    @NotNull(message = "{validation.not_null}")
    private Double longitude;

    private Double accuracy;

    @NotBlank(message = "{validation.not_blank}")
    private String credentialJson;
}
