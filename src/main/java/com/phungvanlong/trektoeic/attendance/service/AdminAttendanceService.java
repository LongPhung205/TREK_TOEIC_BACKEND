package com.phungvanlong.trektoeic.attendance.service;

import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.enums.ApprovalStatus;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface AdminAttendanceService {

    AttendanceRecordDetailResponse toRecordDetail(com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord record);

    /**
     * Giám sát chấm công toàn trung tâm với bộ lọc linh hoạt (CC04).
     */
    Page<AttendanceRecordDetailResponse> getAttendanceRecords(
            Long campusId,
            Long teacherId,
            AttendanceRecordStatus status,
            LocalDateTime fromTime,
            LocalDateTime toTime,
            Pageable pageable
    );

    /**
     * Danh sách các đơn giải trình công (CC04).
     */
    Page<AttendanceAdjustmentResponse> getAdjustments(ApprovalStatus status, Pageable pageable);

    /**
     * Phê duyệt đơn giải trình: Cập nhật giờ công hợp lệ vào attendance_records (CC04 / CC-M02).
     */
    AttendanceAdjustmentResponse approveAdjustment(Long adjustmentId, Long adminId);

    /**
     * Từ chối đơn giải trình kèm phản hồi (CC04 / CC-M02).
     */
    AttendanceAdjustmentResponse rejectAdjustment(Long adjustmentId, Long adminId, String note);

    /**
     * Xuất báo cáo chấm công toàn trung tâm ra file Excel (CC04).
     */
    byte[] exportAttendanceReportExcel(
            Long campusId,
            Long teacherId,
            AttendanceRecordStatus status,
            LocalDateTime fromTime,
            LocalDateTime toTime
    );
}
