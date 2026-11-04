package com.phungvanlong.trektoeic.common.enums;

import lombok.Getter;

/**
 * Standard response messages represented as an Enum for centralized management.
 */
@Getter
public enum ResponseMessage {

    SUCCESS("Thành công"),

    // Auth Messages
    AUTH_REGISTER_SUCCESS("Đăng ký thành công. Vui lòng kiểm tra mã OTP trong email."),
    AUTH_VERIFY_OTP_SUCCESS("Xác thực tài khoản thành công. Bây giờ bạn có thể đăng nhập."),
    AUTH_RESEND_OTP_SUCCESS("Mã OTP mới đã được gửi về email."),
    AUTH_LOGIN_SUCCESS("Đăng nhập thành công"),
    AUTH_REFRESH_TOKEN_SUCCESS("Cấp lại token thành công"),
    AUTH_LOGOUT_SUCCESS("Đăng xuất thành công"),
    AUTH_FORGOT_PASSWORD_SUCCESS("Hướng dẫn đặt lại mật khẩu đã được gửi đến email của bạn."),
    AUTH_RESET_PASSWORD_SUCCESS("Đặt lại mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới."),

    // Account Messages
    ACCOUNT_UPDATE_PROFILE_SUCCESS("Cập nhật hồ sơ cá nhân thành công"),
    ACCOUNT_UPLOAD_AVATAR_SUCCESS("Tải lên ảnh đại diện thành công"),
    ACCOUNT_CHANGE_PASSWORD_SUCCESS("Đổi mật khẩu thành công. Vui lòng ghi nhớ mật khẩu mới."),
    ACCOUNT_REVOKE_SESSION_SUCCESS("Đã thu hồi phiên đăng nhập thành công"),
    ACCOUNT_LOGOUT_ALL_SESSIONS_SUCCESS("Đã đăng xuất khỏi tất cả các thiết bị khác thành công"),
    ACCOUNT_UPDATE_NOTIFICATION_SUCCESS("Cập nhật cấu hình nhận thông báo thành công"),
    ACCOUNT_UPDATE_STATUS_SUCCESS("Cập nhật trạng thái tài khoản thành công"),
    ACCOUNT_UPDATE_ROLE_SUCCESS("Cập nhật vai trò tài khoản thành công");

    private final String message;

    ResponseMessage(String message) {
        this.message = message;
    }

    @Override
    public String toString() {
        return message;
    }
}

