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

    @NotNull(message = "Mã ca dạy không được để trống")
    private Long shiftId;

    @NotNull(message = "Tọa độ vĩ độ (Latitude) không được để trống")
    private Double latitude;

    @NotNull(message = "Tọa độ kinh độ (Longitude) không được để trống")
    private Double longitude;

    private Double accuracy;

    @NotBlank(message = "Dữ liệu xác thực Passkey không được để trống")
    private String credentialJson;
}
