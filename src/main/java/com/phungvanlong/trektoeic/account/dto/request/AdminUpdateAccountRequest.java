package com.phungvanlong.trektoeic.account.dto.request;

import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.Gender;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUpdateAccountRequest {

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    private String email;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng số 0")
    private String phoneNumber;

    @Size(min = 6, message = "Mật khẩu mới tối thiểu 6 ký tự nếu muốn thay đổi")
    private String newPassword;

    @NotNull(message = "Vai trò không được để trống")
    private RoleType role;

    @NotNull(message = "Trạng thái tài khoản không được để trống")
    private AccountStatus statusAccount;

    @NotBlank(message = "Họ và tên không được để trống")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    @Pattern(regexp = "^[\\p{L}\\s]+$", message = "Họ và tên chỉ được chứa chữ cái và khoảng trắng")
    private String fullName;

    private Gender gender;

    @PastOrPresent(message = "Ngày sinh không hợp lệ (không được lớn hơn ngày hiện tại)")
    private LocalDate dateOfBirth;

    @Size(max = 255, message = "Địa chỉ liên hệ tối đa 255 ký tự")
    private String address;

    @Size(max = 500, message = "Tiểu sử giới thiệu tối đa 500 ký tự")
    private String bio;

    private String avatarUrl;

    // Trường thông tin chuyên biệt cho STUDENT
    @Min(value = 10, message = "Mục tiêu điểm TOEIC tối thiểu là 10")
    @Max(value = 990, message = "Mục tiêu điểm TOEIC tối đa là 990")
    private Integer targetScore;

    @Min(value = 0, message = "Điểm thi đầu vào tối thiểu là 0")
    @Max(value = 990, message = "Điểm thi đầu vào tối đa là 990")
    private Integer placementScore;

    // Trường thông tin chuyên biệt cho TEACHER
    @Size(max = 50, message = "Mã giảng viên tối đa 50 ký tự")
    private String teacherCode;

    @Size(max = 150, message = "Chuyên môn giảng dạy tối đa 150 ký tự")
    private String specialization;

    @Min(value = 0, message = "Điểm TOEIC giảng viên tối thiểu là 0")
    @Max(value = 990, message = "Điểm TOEIC giảng viên tối đa là 990")
    private Integer toeicScore;

    @Min(value = 0, message = "Số năm kinh nghiệm không được âm")
    @Max(value = 60, message = "Số năm kinh nghiệm không hợp lệ")
    private Integer experienceYears;

    private String certificateDetails;
}
