package com.phungvanlong.trektoeic.attendance.mapper;

import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceAdjustment;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import org.springframework.stereotype.Component;

/**
 * Mapper for teacher attendance, shift records, and student classroom attendance.
 */
@Component
public class AttendanceMapper {

    public AttendanceRecordDetailResponse toRecordDetailResponse(AttendanceRecord r) {
        if (r == null) {
            return null;
        }

        String teacherName = null;
        Long teacherId = null;
        if (r.getTeacher() != null) {
            teacherId = r.getTeacher().getId();
            teacherName = (r.getTeacher().getUserProfile() != null && r.getTeacher().getUserProfile().getFullName() != null)
                    ? r.getTeacher().getUserProfile().getFullName()
                    : r.getTeacher().getEmail();
        }

        Long shiftId = r.getShift() != null ? r.getShift().getId() : null;
        String shiftCode = r.getShift() != null ? r.getShift().getShiftCode() : null;

        Long campusId = r.getCampus() != null ? r.getCampus().getId() : null;
        String campusName = r.getCampus() != null ? r.getCampus().getName() : null;

        return AttendanceRecordDetailResponse.builder()
                .id(r.getId())
                .shiftId(shiftId)
                .shiftCode(shiftCode)
                .teacherId(teacherId)
                .teacherName(teacherName)
                .campusId(campusId)
                .campusName(campusName)
                .checkInTime(r.getCheckInTime())
                .checkInLat(r.getCheckInLat())
                .checkInLng(r.getCheckInLng())
                .checkInDistanceMeters(r.getCheckInDistanceMeters())
                .checkInIp(r.getCheckInIp())
                .checkInPasskeyNickname(r.getCheckInCredential() != null ? r.getCheckInCredential().getCredentialNickname() : null)
                .checkInUserVerified(r.isCheckInUserVerified())
                .checkOutTime(r.getCheckOutTime())
                .checkOutLat(r.getCheckOutLat())
                .checkOutLng(r.getCheckOutLng())
                .checkOutDistanceMeters(r.getCheckOutDistanceMeters())
                .checkOutIp(r.getCheckOutIp())
                .checkOutPasskeyNickname(r.getCheckOutCredential() != null ? r.getCheckOutCredential().getCredentialNickname() : null)
                .gpsStatus(r.getGpsStatus())
                .networkStatus(r.getNetworkStatus())
                .attendanceStatus(r.getAttendanceStatus())
                .actualTeachingHours(r.getActualTeachingHours())
                .note(r.getNote())
                .build();
    }

    public AttendanceAdjustmentResponse toAdjustmentResponse(AttendanceAdjustment a) {
        if (a == null) {
            return null;
        }

        String teacherName = null;
        Long teacherId = null;
        if (a.getTeacher() != null) {
            teacherId = a.getTeacher().getId();
            teacherName = (a.getTeacher().getUserProfile() != null && a.getTeacher().getUserProfile().getFullName() != null)
                    ? a.getTeacher().getUserProfile().getFullName()
                    : a.getTeacher().getEmail();
        }

        String reviewerName = (a.getReviewedBy() != null && a.getReviewedBy().getUserProfile() != null)
                ? a.getReviewedBy().getUserProfile().getFullName()
                : (a.getReviewedBy() != null ? a.getReviewedBy().getEmail() : null);

        Long attendanceId = a.getAttendance() != null ? a.getAttendance().getId() : null;
        Long shiftId = a.getShift() != null ? a.getShift().getId() : null;
        String shiftCode = a.getShift() != null ? a.getShift().getShiftCode() : null;

        return AttendanceAdjustmentResponse.builder()
                .id(a.getId())
                .attendanceId(attendanceId)
                .shiftId(shiftId)
                .shiftCode(shiftCode)
                .teacherId(teacherId)
                .teacherName(teacherName)
                .adjustmentType(a.getAdjustmentType())
                .requestedCheckIn(a.getRequestedCheckIn())
                .requestedCheckOut(a.getRequestedCheckOut())
                .reason(a.getReason())
                .proofImageUrl(a.getProofImageUrl())
                .approvalStatus(a.getApprovalStatus())
                .adminResponseNote(a.getAdminResponseNote())
                .reviewedByName(reviewerName)
                .reviewedAt(a.getReviewedAt())
                .createdAt(a.getCreatedAt())
                .build();
    }

    public TeachingShiftResponse toShiftResponse(TeachingShift s, AttendanceRecordDetailResponse recordResp) {
        if (s == null) {
            return null;
        }

        CampusEntity campus = s.getCampus();
        String teacherName = null;
        Long teacherId = null;
        if (s.getTeacher() != null) {
            teacherId = s.getTeacher().getId();
            teacherName = (s.getTeacher().getUserProfile() != null && s.getTeacher().getUserProfile().getFullName() != null)
                    ? s.getTeacher().getUserProfile().getFullName()
                    : s.getTeacher().getEmail();
        }

        ScheduledSession session = s.getClassSession();
        Long classSessionId = null;
        Long classId = null;
        String classCode = null;
        String className = null;
        Integer sessionNumber = null;
        String livekitRoomName = null;

        if (session != null) {
            classSessionId = session.getId();
            sessionNumber = session.getSessionNumber();
            livekitRoomName = session.getLivekitRoomName();
            if (session.getCourseClass() != null) {
                classId = session.getCourseClass().getId();
                classCode = session.getCourseClass().getClassCode();
                className = session.getCourseClass().getClassName();
            }
        }

        return TeachingShiftResponse.builder()
                .id(s.getId())
                .shiftCode(s.getShiftCode())
                .teacherId(teacherId)
                .teacherName(teacherName)
                .campusId(campus != null ? campus.getId() : null)
                .campusName(campus != null ? campus.getName() : null)
                .roomName(s.getRoomName())
                .scheduledStartTime(s.getScheduledStartTime())
                .scheduledEndTime(s.getScheduledEndTime())
                .shiftType(s.getShiftType())
                .shiftStatus(s.getShiftStatus())
                .campusLatitude(campus != null ? campus.getLatitude() : null)
                .campusLongitude(campus != null ? campus.getLongitude() : null)
                .geofenceRadiusMeters(campus != null ? campus.getGeofenceRadiusMeters() : 50)
                .allowedWifiSsid(campus != null ? campus.getAllowedWifiSsid() : null)
                .isNetworkEnforced(campus != null ? campus.getIsNetworkEnforced() : false)
                .classSessionId(classSessionId)
                .sessionNumber(sessionNumber)
                .classId(classId)
                .classCode(classCode)
                .className(className)
                .livekitRoomName(livekitRoomName)
                .attendanceRecord(recordResp)
                .build();
    }

    public AttendanceRecordResponse toAttendanceResponse(ClassAttendance entity) {
        if (entity == null) {
            return null;
        }

        String studentName = "";
        String studentEmail = "";
        Long studentId = null;
        if (entity.getStudent() != null) {
            studentId = entity.getStudent().getId();
            studentEmail = entity.getStudent().getEmail();
            studentName = entity.getStudent().getEmail();
        }

        Long classId = entity.getCourseClass() != null ? entity.getCourseClass().getId() : null;
        String recordedByName = entity.getRecordedBy() != null ? entity.getRecordedBy().getEmail() : "Hệ thống";

        return AttendanceRecordResponse.builder()
                .id(entity.getId())
                .classId(classId)
                .studentId(studentId)
                .studentName(studentName)
                .studentEmail(studentEmail)
                .sessionOrder(entity.getSessionOrder())
                .attendanceDate(entity.getAttendanceDate())
                .status(entity.getStatus())
                .statusDescription(entity.getStatus() != null ? entity.getStatus().getDescription() : "")
                .notes(entity.getNotes())
                .recordedById(entity.getRecordedBy() != null ? entity.getRecordedBy().getId() : null)
                .recordedByName(recordedByName)
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
