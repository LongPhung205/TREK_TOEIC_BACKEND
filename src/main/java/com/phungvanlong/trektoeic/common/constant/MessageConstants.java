package com.phungvanlong.trektoeic.common.constant;

import com.phungvanlong.trektoeic.common.enums.ResponseMessage;

/**
 * Reusable string constants for API success responses and notifications.
 */
public final class MessageConstants {

    private MessageConstants() {
        // Prevent instantiation
    }

    public static final String SUCCESS = ResponseMessage.SUCCESS.getMessage();

    public static final class Auth {
        private Auth() {}

        public static final String REGISTER_SUCCESS = "Đăng ký thành công. Vui lòng kiểm tra mã OTP trong email.";
        public static final String VERIFY_OTP_SUCCESS = "Xác thực tài khoản thành công. Bây giờ bạn có thể đăng nhập.";
        public static final String RESEND_OTP_SUCCESS = "Mã OTP mới đã được gửi về email.";
        public static final String LOGIN_SUCCESS = "Đăng nhập thành công";
        public static final String REFRESH_TOKEN_SUCCESS = "Cấp lại token thành công";
        public static final String LOGOUT_SUCCESS = "Đăng xuất thành công";
        public static final String FORGOT_PASSWORD_SUCCESS = "Hướng dẫn đặt lại mật khẩu đã được gửi đến email của bạn.";
        public static final String RESET_PASSWORD_SUCCESS = "Đặt lại mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới.";
    }

    public static final class Account {
        private Account() {}

        public static final String UPDATE_PROFILE_SUCCESS = "Cập nhật hồ sơ cá nhân thành công";
        public static final String UPLOAD_AVATAR_SUCCESS = "Tải lên ảnh đại diện thành công";
        public static final String CHANGE_PASSWORD_SUCCESS = "Đổi mật khẩu thành công. Vui lòng ghi nhớ mật khẩu mới.";
        public static final String REVOKE_SESSION_SUCCESS = "Đã thu hồi phiên đăng nhập thành công";
        public static final String LOGOUT_ALL_SESSIONS_SUCCESS = "Đã đăng xuất khỏi tất cả các thiết bị khác thành công";
        public static final String UPDATE_NOTIFICATION_SUCCESS = "Cập nhật cấu hình nhận thông báo thành công";
        public static final String UPDATE_STATUS_SUCCESS = "Cập nhật trạng thái tài khoản thành công";
        public static final String UPDATE_ROLE_SUCCESS = "Cập nhật vai trò tài khoản thành công";
    }
}

