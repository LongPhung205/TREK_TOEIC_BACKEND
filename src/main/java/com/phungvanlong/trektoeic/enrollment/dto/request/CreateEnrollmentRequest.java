package com.phungvanlong.trektoeic.enrollment.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request payload for creating a new course enrollment seat reservation (DK03).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateEnrollmentRequest {

    @NotNull(message = "Vui lòng chọn lớp học để đăng ký")
    private Long classId;

    @NotBlank(message = "Họ và tên không được để trống")
    private String studentName;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^0[0-9]{9}$", message = "Số điện thoại không đúng định dạng 10 chữ số bắt đầu bằng số 0")
    private String studentPhone;

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng chuẩn")
    private String studentEmail;

    private String voucherCode;

    private String note;

    @AssertTrue(message = "Vui lòng đồng ý với quy chế đào tạo của trung tâm trước khi đăng ký")
    private boolean termsAgreed;
}

