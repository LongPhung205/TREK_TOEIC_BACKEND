package com.phungvanlong.trektoeic.classroom.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCampusGeofenceRequest {

    @NotNull(message = "{validation.not_null}")
    @DecimalMin(value = "-90.0", message = "{validation.decimal_min}")
    @DecimalMax(value = "90.0", message = "{validation.decimal_max}")
    private Double latitude;

    @NotNull(message = "{validation.not_null}")
    @DecimalMin(value = "-180.0", message = "{validation.decimal_min}")
    @DecimalMax(value = "180.0", message = "{validation.decimal_max}")
    private Double longitude;

    @NotNull(message = "{validation.not_null}")
    @Min(value = 30, message = "{validation.min_value}")
    @Max(value = 500, message = "{validation.max_value}")
    private Integer geofenceRadiusMeters;

    private String allowedIpRanges;
    private String allowedWifiSsid;
    private Boolean isNetworkEnforced;
}
