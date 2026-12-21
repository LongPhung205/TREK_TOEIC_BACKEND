package com.phungvanlong.trektoeic.common.exception;

import lombok.*;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Standard error codes, messages and HTTP status mappings for TREK_TOEIC.
 */
@Getter
public enum ErrorCode {

    SUCCESS(1000, "Thành công", HttpStatus.OK),
    UNCATEGORIZED_EXCEPTION(9999, "Lỗi hệ thống không xác định", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_KEY(1001, "Thông tin không hợp lệ", HttpStatus.BAD_REQUEST),
    USER_EXISTED(1002, "Tài khoản đã tồn tại trong hệ thống", HttpStatus.BAD_REQUEST),
    EMAIL_EXISTED(1003, "Email đã được sử dụng cho một tài khoản khác", HttpStatus.BAD_REQUEST),
    PHONE_EXISTED(1004, "Số điện thoại đã được sử dụng cho một tài khoản khác", HttpStatus.BAD_REQUEST),
    USER_NOT_FOUND(1005, "Không tìm thấy thông tin tài khoản", HttpStatus.NOT_FOUND),
    INVALID_CREDENTIALS(1006, "Tài khoản hoặc mật khẩu không chính xác", HttpStatus.UNAUTHORIZED),
    ACCOUNT_LOCKED(1007, "Tài khoản tạm thời bị khóa do đăng nhập sai nhiều lần. Vui lòng thử lại sau 15 phút.", HttpStatus.FORBIDDEN),
    ACCOUNT_NOT_ACTIVE(1008, "Tài khoản chưa được kích hoạt. Vui lòng xác thực mã OTP gửi về email.", HttpStatus.FORBIDDEN),
    ACCOUNT_BANNED(1009, "Tài khoản đã bị đình chỉ hoạt động", HttpStatus.FORBIDDEN),
    OTP_INVALID(1010, "Mã xác thực OTP không chính xác", HttpStatus.BAD_REQUEST),
    OTP_EXPIRED(1011, "Mã xác thực OTP đã hết hạn hoặc không tồn tại", HttpStatus.BAD_REQUEST),
    OTP_COOLDOWN(1012, "Vui lòng chờ 60 giây trước khi yêu cầu gửi lại mã OTP", HttpStatus.TOO_MANY_REQUESTS),
    TOKEN_INVALID(1013, "Token xác thực không hợp lệ", HttpStatus.UNAUTHORIZED),
    TOKEN_EXPIRED(1014, "Phiên đăng nhập đã hết hạn", HttpStatus.UNAUTHORIZED),
    TOKEN_BLACKLISTED(1015, "Phiên đăng nhập đã kết thúc (token đã bị thu hồi)", HttpStatus.UNAUTHORIZED),
    RESET_TOKEN_INVALID(1016, "Mã khôi phục mật khẩu không hợp lệ hoặc đã qua sử dụng", HttpStatus.BAD_REQUEST),
    RESET_TOKEN_EXPIRED(1017, "Mã khôi phục mật khẩu đã hết hiệu lực (quá 15 phút)", HttpStatus.BAD_REQUEST),
    PASSWORDS_DO_NOT_MATCH(1018, "Mật khẩu xác nhận không trùng khớp", HttpStatus.BAD_REQUEST),
    VALIDATION_FAILED(1019, "Dữ liệu gửi lên không đúng định dạng", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(1020, "Chưa xác thực danh tính. Vui lòng đăng nhập lại.", HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(1021, "Bạn không có quyền truy cập vào tài nguyên này", HttpStatus.FORBIDDEN),
    EMAIL_SEND_FAILED(1022, "Không thể gửi email thông báo. Vui lòng thử lại sau.", HttpStatus.INTERNAL_SERVER_ERROR),
    FILE_TOO_LARGE(1023, "Dung lượng tệp vượt quá giới hạn tối đa cho phép (10MB)", HttpStatus.BAD_REQUEST),
    FILE_INVALID_FORMAT(1024, "Định dạng tệp không được hỗ trợ. Chỉ chấp nhận các định dạng ảnh: JPG, PNG, WEBP", HttpStatus.BAD_REQUEST),
    FILE_STORAGE_FAILED(1025, "Không thể lưu trữ tệp tin. Vui lòng thử lại sau.", HttpStatus.INTERNAL_SERVER_ERROR),
    CURRENT_PASSWORD_INCORRECT(1026, "Mật khẩu hiện tại không chính xác", HttpStatus.BAD_REQUEST),
    NEW_PASSWORD_SAME_AS_OLD(1027, "Mật khẩu mới không được trùng với mật khẩu hiện tại", HttpStatus.BAD_REQUEST),
    SESSION_NOT_FOUND(1028, "Không tìm thấy phiên làm việc yêu cầu", HttpStatus.NOT_FOUND),
    COURSE_NOT_FOUND(1030, "Không tìm thấy thông tin khóa học", HttpStatus.NOT_FOUND),
    CATEGORY_NOT_FOUND(1031, "Không tìm thấy danh mục khóa học", HttpStatus.NOT_FOUND),
    CLASS_NOT_FOUND(1032, "Không tìm thấy thông tin lớp học", HttpStatus.NOT_FOUND),
    CLASS_FULL(1033, "Lớp học đã đủ sĩ số học viên, vui lòng chọn lớp học khác", HttpStatus.BAD_REQUEST),
    CLASS_NOT_OPEN(1034, "Lớp học hiện tại không mở tiếp nhận đăng ký", HttpStatus.BAD_REQUEST),
    VOUCHER_NOT_FOUND(1035, "Mã giảm giá không tồn tại trên hệ thống", HttpStatus.NOT_FOUND),
    VOUCHER_EXPIRED(1036, "Mã giảm giá đã hết thời hạn áp dụng", HttpStatus.BAD_REQUEST),
    VOUCHER_NOT_STARTED(1037, "Mã giảm giá chưa đến thời điểm có hiệu lực", HttpStatus.BAD_REQUEST),
    VOUCHER_INACTIVE(1038, "Mã giảm giá đã bị tạm ngừng kích hoạt", HttpStatus.BAD_REQUEST),
    VOUCHER_LIMIT_EXCEEDED(1039, "Mã giảm giá đã hết lượt sử dụng cho phép", HttpStatus.BAD_REQUEST),
    VOUCHER_MIN_ORDER_NOT_MET(1040, "Đơn đăng ký chưa đạt giá trị tối thiểu để áp dụng mã giảm giá này", HttpStatus.BAD_REQUEST),
    ENROLLMENT_NOT_FOUND(1041, "Không tìm thấy thông tin đơn đăng ký ghi danh", HttpStatus.NOT_FOUND),
    ENROLLMENT_ALREADY_EXISTS(1042, "Học viên với số điện thoại hoặc email này đã đăng ký giữ chỗ trong lớp học", HttpStatus.BAD_REQUEST),
    TERMS_NOT_AGREED(1043, "Vui lòng tích đồng ý với quy chế đào tạo của trung tâm trước khi đăng ký", HttpStatus.BAD_REQUEST),
    ENROLLMENT_CANNOT_BE_CONFIRMED(1044, "Đơn đăng ký đã hết hạn hoặc đã bị hủy, không thể xác nhận thanh toán", HttpStatus.BAD_REQUEST),
    RATE_LIMIT_EXCEEDED(1045, "Bạn đã gửi yêu cầu quá nhiều lần. Vui lòng chờ ít phút và thử lại.", HttpStatus.TOO_MANY_REQUESTS),
    COURSE_CODE_EXISTED(1046, "Mã khóa học đã tồn tại trên hệ thống", HttpStatus.BAD_REQUEST),
    CLASS_CODE_EXISTED(1047, "Mã lớp học đã tồn tại trên hệ thống", HttpStatus.BAD_REQUEST),
    VOUCHER_CODE_EXISTED(1048, "Mã giảm giá đã tồn tại trên hệ thống", HttpStatus.BAD_REQUEST),
    COURSE_HAS_ACTIVE_STUDENTS(1049, "Khóa học đang có lớp học có học viên đăng ký, không thể xóa trực tiếp. Vui lòng chuyển trạng thái sang Tạm Dừng hoặc Lưu Trữ.", HttpStatus.BAD_REQUEST),
    CLASS_HAS_ACTIVE_STUDENTS(1050, "Lớp học đã có học viên đăng ký giữ chỗ, không thể xóa. Vui lòng chuyển trạng thái sang Đã Đóng.", HttpStatus.BAD_REQUEST),
    CLASSROOM_NOT_FOUND(1051, "Không tìm thấy thông tin phòng học", HttpStatus.NOT_FOUND),
    CLASSROOM_CODE_EXISTED(1052, "Mã phòng học đã tồn tại trên hệ thống", HttpStatus.BAD_REQUEST),
    SCHEDULE_ROOM_CONFLICT(1053, "Phòng học đã bị trùng lịch với buổi học khác", HttpStatus.BAD_REQUEST),
    SCHEDULE_TEACHER_CONFLICT(1054, "Giảng viên đã có lịch dạy trùng khung giờ này", HttpStatus.BAD_REQUEST),
    SCHEDULE_CAPACITY_EXCEEDED(1055, "Sức chứa của phòng học nhỏ hơn sĩ số tối đa của lớp", HttpStatus.BAD_REQUEST),
    CLASS_SESSION_NOT_FOUND(1056, "Không tìm thấy buổi học yêu cầu", HttpStatus.NOT_FOUND),
    TRANSFER_REQUEST_NOT_FOUND(1057, "Không tìm thấy yêu cầu chuyển lớp", HttpStatus.NOT_FOUND),
    SUSPENSION_REQUEST_NOT_FOUND(1058, "Không tìm thấy yêu cầu bảo lưu", HttpStatus.NOT_FOUND),
    CAMPUS_NOT_FOUND(1060, "Không tìm thấy thông tin cơ sở", HttpStatus.NOT_FOUND),
    CAMPUS_CODE_EXISTED(1061, "Mã cơ sở đã tồn tại trên hệ thống", HttpStatus.BAD_REQUEST),
    CAMPUS_HAS_CLASSROOMS(1062, "Cơ sở đang chứa phòng học trực thuộc, không thể xóa", HttpStatus.BAD_REQUEST),
    VOUCHER_USAGE_LIMIT_INVALID(1063, "Giới hạn sử dụng không thể nhỏ hơn số lượt mã đã được áp dụng", HttpStatus.BAD_REQUEST),
    VOUCHER_DATE_INVALID(1064, "Ngày kết thúc áp dụng phải sau ngày bắt đầu", HttpStatus.BAD_REQUEST),
    LESSON_NOT_FOUND(1070, "Không tìm thấy thông tin bài học trong giáo trình", HttpStatus.NOT_FOUND),
    SESSION_ORDER_EXISTED(1071, "Thứ tự buổi học đã tồn tại trong khóa học", HttpStatus.BAD_REQUEST),
    ATTENDANCE_NOT_FOUND(1072, "Không tìm thấy dữ liệu điểm danh", HttpStatus.NOT_FOUND),
    HOMEWORK_NOT_FOUND(1080, "Không tìm thấy bài tập về nhà", HttpStatus.NOT_FOUND),
    SUBMISSION_NOT_FOUND(1081, "Không tìm thấy bài nộp của học viên", HttpStatus.NOT_FOUND),
    SUBMISSION_PAST_DUE(1082, "Bài tập đã hết hạn nộp và không cho phép nộp muộn", HttpStatus.BAD_REQUEST),
    EVALUATION_NOT_FOUND(1083, "Không tìm thấy phiếu đánh giá định kỳ", HttpStatus.NOT_FOUND),
    LIVE_ROOM_NOT_FOUND(1090, "Không tìm thấy phòng học trực tuyến", HttpStatus.NOT_FOUND),
    LIVE_QUIZ_NOT_FOUND(1091, "Không tìm thấy phiên trắc nghiệm TOEIC", HttpStatus.NOT_FOUND),
    LIVE_QUIZ_NOT_ACTIVE(1092, "Phiên trắc nghiệm đã kết thúc hoặc không còn khả dụng", HttpStatus.BAD_REQUEST),
    LIVE_EXAM_ALREADY_SUBMITTED(1093, "Đã có học viên nộp bài; kỳ thi cần diễn ra đến hết thời gian", HttpStatus.BAD_REQUEST),
    LIVE_ROOM_NOT_OPEN(1094, "Giảng viên hoặc quản trị viên chưa mở buổi học trực tuyến", HttpStatus.FORBIDDEN),
    TEST_NOT_FOUND(1100, "Không tìm thấy đề thi yêu cầu", HttpStatus.NOT_FOUND),
    QUESTION_NOT_FOUND(1101, "Không tìm thấy câu hỏi yêu cầu", HttpStatus.NOT_FOUND),
    PASSAGE_NOT_FOUND(1102, "Không tìm thấy bài đọc hoặc đoạn hội thoại", HttpStatus.NOT_FOUND),
    TEST_CODE_EXISTED(1103, "Mã đề thi đã tồn tại trên hệ thống", HttpStatus.BAD_REQUEST),
    QUESTION_CODE_EXISTED(1104, "Mã câu hỏi đã tồn tại trên hệ thống", HttpStatus.BAD_REQUEST),
    QUESTION_PART2_OPTION_D_NOT_ALLOWED(1105, "Câu hỏi Part 2 chỉ có 3 đáp án (A, B, C), không được chứa đáp án D", HttpStatus.BAD_REQUEST),
    QUESTION_PART2_INVALID_CORRECT_OPTION(1106, "Đáp án đúng của câu hỏi Part 2 chỉ có thể là A, B hoặc C", HttpStatus.BAD_REQUEST),
    QUESTION_IMAGE_REQUIRED(1107, "Câu hỏi Part 1 bắt buộc phải có hình ảnh đính kèm", HttpStatus.BAD_REQUEST),
    QUESTION_AUDIO_REQUIRED(1108, "Các câu hỏi phần Listening (Part 1, 2, 3, 4) bắt buộc phải có tệp âm thanh", HttpStatus.BAD_REQUEST),
    QUESTION_PASSAGE_REQUIRED(1109, "Câu hỏi Part 3, 4, 6, 7 bắt buộc phải thuộc một bài đọc hoặc đoạn hội thoại (passage)", HttpStatus.BAD_REQUEST),
    QUESTION_EXPLANATION_TOO_SHORT(1110, "Lời giải thích cho câu hỏi phải có độ dài tối thiểu 20 ký tự", HttpStatus.BAD_REQUEST),
    MEDIA_TYPE_NOT_SUPPORTED(1111, "Loại tệp phương tiện không được hỗ trợ. Chỉ chấp nhận 'image' hoặc 'audio'", HttpStatus.BAD_REQUEST),
    AUDIO_FILE_TOO_LARGE(1112, "Dung lượng tệp âm thanh vượt quá giới hạn tối đa cho phép (30MB)", HttpStatus.BAD_REQUEST),
    AUDIO_FILE_INVALID_FORMAT(1113, "Định dạng tệp âm thanh không được hỗ trợ. Chỉ chấp nhận các định dạng: MP3, WAV, M4A, AAC, OGG", HttpStatus.BAD_REQUEST),
    PASSAGE_CODE_EXISTED(1114, "Mã bài đọc hoặc đoạn hội thoại đã tồn tại trên hệ thống", HttpStatus.BAD_REQUEST),
    TEST_NOT_MODIFIABLE(1115, "Đề thi không ở trạng thái Bản nháp (DRAFT) hoặc Bị từ chối (REJECTED), không thể chỉnh sửa câu hỏi", HttpStatus.BAD_REQUEST),
    IMPORT_FILE_EMPTY(1116, "Tệp dữ liệu import không được để trống", HttpStatus.BAD_REQUEST),
    IMPORT_JSON_INVALID_FORMAT(1117, "Định dạng tệp JSON import không đúng cấu trúc danh sách Part TOEIC", HttpStatus.BAD_REQUEST),
    NOT_ENOUGH_QUESTIONS(1118, "Ngân hàng câu hỏi không đủ số lượng câu hỏi phù hợp để tạo đề thi ngẫu nhiên", HttpStatus.BAD_REQUEST),
    TEST_INVALID_STATUS_TRANSITION(1119, "Chuyển đổi trạng thái đề thi không hợp lệ", HttpStatus.BAD_REQUEST),
    TEST_REJECTION_REASON_REQUIRED(1120, "Lý do từ chối đề thi không được để trống", HttpStatus.BAD_REQUEST),
    TEST_QUESTION_COUNT_INVALID(1121, "Số lượng câu hỏi trong đề thi không khớp với quy chuẩn loại đề", HttpStatus.BAD_REQUEST),
    TEST_MISSING_AUDIO(1122, "Các câu hỏi phần Nghe trong đề thi vẫn còn câu thiếu tệp âm thanh", HttpStatus.BAD_REQUEST),
    TEST_INCOMPLETE_QUESTIONS(1123, "Đề thi vẫn còn câu hỏi chưa hoàn thiện dữ liệu hoặc thiếu lời giải thích", HttpStatus.BAD_REQUEST),
    IMPORT_FAILED(1124, "Quá trình import dữ liệu thất bại", HttpStatus.BAD_REQUEST),
    EXPORT_FAILED(1125, "Quá trình xuất tệp dữ liệu thất bại", HttpStatus.INTERNAL_SERVER_ERROR),
    ATTEMPT_NOT_FOUND(1130, "Không tìm thấy lượt thi yêu cầu", HttpStatus.NOT_FOUND),
    ATTEMPT_NOT_IN_PROGRESS(1131, "Lượt thi này đã kết thúc hoặc không còn hiệu lực", HttpStatus.BAD_REQUEST),
    ATTEMPT_NOT_COMPLETED(1132, "Lượt thi chưa hoàn thành, không thể xem lời giải chi tiết", HttpStatus.BAD_REQUEST),
    TEST_NOT_PUBLISHED(1133, "Đề thi chưa được xuất bản hoặc đang bị tạm khóa", HttpStatus.BAD_REQUEST),
    ATTEMPT_ACCESS_DENIED(1134, "Bạn không có quyền truy cập vào lượt thi của học viên khác", HttpStatus.FORBIDDEN),

    // WebAuthn & Attendance Authentication (FC_chamcong)
    WEBAUTHN_CHALLENGE_NOT_FOUND(1140, "Yêu cầu xác thực WebAuthn đã hết hạn hoặc không tồn tại. Vui lòng thử lại.", HttpStatus.BAD_REQUEST),
    WEBAUTHN_REGISTRATION_FAILED(1141, "Đăng ký thiết bị Passkey thất bại. Vui lòng kiểm tra lại thiết bị phần cứng.", HttpStatus.BAD_REQUEST),
    WEBAUTHN_ASSERTION_FAILED(1142, "Xác thực Passkey (PIN/Sinh trắc học) thất bại hoặc không hợp lệ.", HttpStatus.UNAUTHORIZED),
    WEBAUTHN_MAX_CREDENTIALS_REACHED(1143, "Mỗi giảng viên chỉ được liên kết tối đa 3 thiết bị Passkey.", HttpStatus.BAD_REQUEST),
    WEBAUTHN_CREDENTIAL_NOT_FOUND(1144, "Không tìm thấy thiết bị Passkey yêu cầu.", HttpStatus.NOT_FOUND),
    ATTENDANCE_SHIFT_NOT_FOUND(1145, "Không tìm thấy ca dạy yêu cầu.", HttpStatus.NOT_FOUND),
    ATTENDANCE_ALREADY_CHECKED_IN(1146, "Ca dạy này đã được Check-in trước đó.", HttpStatus.BAD_REQUEST),
    ATTENDANCE_NOT_CHECKED_IN(1147, "Ca dạy chưa được Check-in, không thể thực hiện Check-out.", HttpStatus.BAD_REQUEST),
    ATTENDANCE_ALREADY_CHECKED_OUT(1148, "Ca dạy này đã hoàn tất Check-out.", HttpStatus.BAD_REQUEST),
    ATTENDANCE_OUT_OF_GEOFENCE(1149, "Vị trí của bạn nằm ngoài bán kính cho phép của cơ sở đào tạo.", HttpStatus.BAD_REQUEST),
    ATTENDANCE_NETWORK_INVALID(1150, "Thiết bị không kết nối đúng mạng Wi-Fi trung tâm của cơ sở.", HttpStatus.BAD_REQUEST),
    ATTENDANCE_TIME_NOT_ALLOWED(1151, "Chưa đến khung giờ cho phép chấm công hoặc ca dạy đã kết thúc.", HttpStatus.BAD_REQUEST),
    ATTENDANCE_ADJUSTMENT_NOT_FOUND(1152, "Không tìm thấy đơn giải trình chấm công yêu cầu.", HttpStatus.NOT_FOUND),
    ATTENDANCE_ADJUSTMENT_ALREADY_REVIEWED(1153, "Đơn giải trình chấm công này đã được xử lý duyệt hoặc từ chối trước đó.", HttpStatus.BAD_REQUEST),

    // Payment Management (FC_thanhtoan)
    ENROLLMENT_ALREADY_CONFIRMED(1043, "Đơn đăng ký đã được xác nhận thanh toán trước đó.", HttpStatus.BAD_REQUEST),
    TRANSACTION_NOT_FOUND(1160, "Không tìm thấy thông tin giao dịch thanh toán.", HttpStatus.NOT_FOUND),
    RECEIPT_NOT_FOUND(1161, "Không tìm thấy biên lai thanh toán yêu cầu.", HttpStatus.NOT_FOUND),
    REMEDIATION_SESSION_UNAVAILABLE(1162, "Buổi học không có câu hỏi hoặc đề thi đã xuất bản phù hợp.", HttpStatus.CONFLICT),
    REMEDIATION_DAY_NOT_AVAILABLE(1163, "Buổi học này chưa đến lượt hoặc đã được hoàn thành.", HttpStatus.CONFLICT);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
