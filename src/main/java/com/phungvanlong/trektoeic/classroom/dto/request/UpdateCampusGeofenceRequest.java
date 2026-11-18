package com.phungvanlong.trektoeic.classroom.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCampusGeofenceRequest {

    @NotNull(message = "Tọa độ vĩ độ (Latitude) không được để trống")
    @DecimalMin(value = "-90.0", message = "Tọa độ vĩ độ (Latitude) phải từ -90 đến 90")
    @DecimalMax(value = "90.0", message = "Tọa độ vĩ độ (Latitude) phải từ -90 đến 90")
    private Double latitude;

    @NotNull(message = "Tọa độ kinh độ (Longitude) không được để trống")
    @DecimalMin(value = "-180.0", message = "Tọa độ kinh độ (Longitude) phải từ -180 đến 180")
    @DecimalMax(value = "180.0", message = "Tọa độ kinh độ (Longitude) phải từ -180 đến 180")
    private Double longitude;

    @NotNull(message = "Bán kính Geofence không được để trống")
    @Min(value = 30, message = "Bán kính Geofence tối thiểu là 30 mét")
    @Max(value = 500, message = "Bán kính Geofence tối đa là 500 mét")
    private Integer geofenceRadiusMeters;

    private String allowedIpRanges;
    private String allowedWifiSsid;
    private Boolean isNetworkEnforced;
}
