package com.phungvanlong.trektoeic.classroom.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateCampusRequest {

    @NotBlank(message = "Mã cơ sở không được để trống")
    @Size(max = 50, message = "Mã cơ sở tối đa 50 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Mã cơ sở chỉ chứa chữ cái, số, dấu gạch dưới và gạch nối")
    private String code;

    @NotBlank(message = "Tên cơ sở không được để trống")
    @Size(max = 100, message = "Tên cơ sở tối đa 100 ký tự")
    private String name;

    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String address;

    @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
    private String phone;

    @Builder.Default
    private String status = "ACTIVE";
}

