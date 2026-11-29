package com.phungvanlong.trektoeic.attendance.service;

import com.phungvanlong.trektoeic.attendance.dto.request.CheckInRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.CheckOutRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SubmitAdjustmentRequest;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;

import java.util.List;

public interface TeacherAttendanceAuthService {

    /**
     * Lấy danh sách ca dạy hôm nay của giảng viên (CC01).
     */
    List<TeachingShiftResponse> getTodayShifts(Long teacherId);

    /**
     * Thực hiện Check-in ca dạy với quy trình xác thực 5 tầng tuần tự:
     * 1. JWT (teacherId)
     * 2. WebAuthn Passkey (PIN / Sinh trắc qua Yubico Server)
     * 3. GPS Geofencing (Khoảng cách Haversine <= Bán kính cơ sở)
     * 4. Network IP Validation (Đối chiếu IP Whitelist cơ sở nếu có)
     * 5. Ghi nhận thời gian, đánh giá Đúng giờ / Đi muộn
     */
    AttendanceRecordDetailResponse checkIn(Long teacherId, CheckInRequest request, String clientIp);

    /**
     * Thực hiện Check-out ca dạy với xác thực Passkey & GPS:
     * Ghi nhận giờ về, tính toán tổng số giờ giảng dạy thực tế, đánh giá Về sớm.
     */
    AttendanceRecordDetailResponse checkOut(Long teacherId, CheckOutRequest request, String clientIp);

    /**
     * Lấy lịch sử chấm công theo tháng của giảng viên (CC03).
     */
    List<AttendanceRecordDetailResponse> getAttendanceHistory(Long teacherId, Integer year, Integer month);

    /**
     * Giảng viên nộp đơn giải trình công (CC03 / CC-M01).
     */
    AttendanceAdjustmentResponse submitAdjustment(Long teacherId, SubmitAdjustmentRequest request);

    /**
     * Xem danh sách các đơn giải trình của giảng viên (CC03).
     */
    List<AttendanceAdjustmentResponse> getMyAdjustments(Long teacherId);
}
