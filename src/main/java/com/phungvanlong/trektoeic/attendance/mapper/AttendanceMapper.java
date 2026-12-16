package com.phungvanlong.trektoeic.attendance.mapper;

import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.StudentRosterItemResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassRosterResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassAttendanceItemResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceSessionDataResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceOverviewResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.SessionAttendanceOverviewResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAuditEntryResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AtRiskStudentResponse;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendanceAudit;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceAdjustment;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import org.springframework.stereotype.Component;

/**
 * Mapper for teacher attendance, shift records, and student classroom attendance.
 */
@Component
public class AttendanceMapper {

    public StudentRosterItemResponse toStudentRosterItem(CourseEnrollment enrollment, Long studentId,
                                                         long attendedCount, long absentCount, boolean atRisk) {
        return StudentRosterItemResponse.builder().enrollmentId(enrollment.getId()).studentId(studentId)
            .studentName(enrollment.getStudentName()).studentEmail(enrollment.getStudentEmail())
            .studentPhone(enrollment.getStudentPhone()).entryTestScore(enrollment.getEntryTestScore())
            .targetScore(enrollment.getTargetScore()).attendanceRate(enrollment.getAttendanceRate())
            .homeworkCompletionRate(enrollment.getHomeworkCompletionRate())
            .academicStatus(enrollment.getAcademicStatus())
            .academicStatusDescription(enrollment.getAcademicStatus() != null
                ? enrollment.getAcademicStatus().getDescription() : "")
            .riskWarningLevel(enrollment.getRiskWarningLevel())
            .riskWarningDescription(enrollment.getRiskWarningLevel() != null
                ? enrollment.getRiskWarningLevel().getDescription() : "")
            .riskNotes(enrollment.getRiskNotes()).attendedSessionsCount(attendedCount)
            .absentSessionsCount(absentCount).isAtRisk(atRisk).build();
    }

    public ClassRosterResponse toClassRosterResponse(CourseClass courseClass, int totalSessions,
                                                     long completedSessions, int totalStudents, double averageRate, long atRiskCount,
                                                     java.util.List<StudentRosterItemResponse> students) {
        return ClassRosterResponse.builder().classId(courseClass.getId()).classCode(courseClass.getClassCode())
            .className(courseClass.getClassName())
            .courseName(courseClass.getCourse() != null ? courseClass.getCourse().getCourseName() : "")
            .totalSessions(totalSessions).completedSessions(completedSessions).totalStudents(totalStudents)
            .averageAttendanceRate(averageRate).atRiskCount(atRiskCount).students(students).build();
    }

    public ClassAttendanceItemResponse toClassAttendanceItem(Long id, Long classId, Integer sessionNumber,
                                                             Long studentId, String studentName, String studentEmail, String status, String attendanceType,
                                                             String note, java.time.LocalDateTime markedAt) {
        return ClassAttendanceItemResponse.builder().id(id).courseClassId(classId).sessionNumber(sessionNumber)
            .studentId(studentId).studentName(studentName).studentEmail(studentEmail).status(status)
            .attendanceType(attendanceType).note(note).markedAt(markedAt).build();
    }

    public AttendanceSessionDataResponse toSessionData(Long classId, Integer sessionNumber,
                                                       java.util.List<ClassAttendanceItemResponse> items, int present, int absent, int excused, int late) {
        return AttendanceSessionDataResponse.builder().courseClassId(classId).sessionNumber(sessionNumber)
            .totalStudents(items.size()).presentCount(present).absentCount(absent).excusedCount(excused)
            .lateCount(late).attendances(items).build();
    }

    public SessionAttendanceOverviewResponse toSessionOverview(Integer sessionNumber,
                                                               java.time.LocalDate sessionDate, int totalStudents, int markedCount, int present, int late,
                                                               int absent, int excused, double attendanceRate, boolean attendanceMarked) {
        return SessionAttendanceOverviewResponse.builder().sessionNumber(sessionNumber).sessionDate(sessionDate)
            .totalStudents(totalStudents).markedStudentCount(markedCount).presentCount(present).lateCount(late)
            .absentCount(absent).excusedCount(excused).attendanceRatePercent(attendanceRate)
            .attendanceMarked(attendanceMarked).build();
    }

    public AttendanceOverviewResponse toAttendanceOverview(Long classId, int totalStudents, int totalSessions,
                                                           int markedSessions, int totalPresent, int totalLate, int totalAbsent, int totalExcused,
                                                           double averageRate, java.util.List<SessionAttendanceOverviewResponse> sessions) {
        return AttendanceOverviewResponse.builder().courseClassId(classId).totalStudents(totalStudents)
            .totalSessions(totalSessions).markedSessionCount(markedSessions).totalPresentCount(totalPresent)
            .totalLateCount(totalLate).totalAbsentCount(totalAbsent).totalExcusedCount(totalExcused)
            .averageAttendanceRatePercent(averageRate).sessions(sessions).build();
    }

    public AttendanceAuditEntryResponse toAuditEntry(ClassAttendanceAudit audit, String studentName,
                                                     String actorName) {
        Account student = audit.getStudent();
        Account actor = audit.getActor();
        return AttendanceAuditEntryResponse.builder().id(audit.getId()).attendanceId(audit.getAttendance().getId())
            .studentId(student.getId()).studentName(studentName).actorId(actor == null ? null : actor.getId())
            .actorName(actorName).actorEmail(actor == null ? null : actor.getEmail())
            .sessionNumber(audit.getSessionOrder()).action(audit.getAction())
            .previousStatus(toDisplayStatus(audit.getPreviousStatus()))
            .newStatus(toDisplayStatus(audit.getNewStatus())).previousNote(audit.getPreviousNotes())
            .newNote(audit.getNewNotes()).changedAt(audit.getChangedAt()).build();
    }

    public AtRiskStudentResponse toAtRiskStudentResponse(CourseEnrollment enrollment, Long studentId,
                                                         Long classId, String classCode, String className, double rate, int consecutiveAbsences,
                                                         int totalAbsences, String academicStatus, String riskLevel, boolean locked,
                                                         java.time.LocalDateTime lockedAt) {
        return AtRiskStudentResponse.builder().enrollmentId(enrollment.getId()).studentId(studentId)
            .studentName(enrollment.getStudentName()).studentEmail(enrollment.getStudentEmail())
            .studentPhone(enrollment.getStudentPhone()).courseClassId(classId).classCode(classCode)
            .className(className).attendanceRatePercent(rate).consecutiveAbsences(consecutiveAbsences)
            .totalAbsences(totalAbsences).academicStatus(academicStatus).riskLevel(riskLevel)
            .isLocked(locked).lockedAt(lockedAt).lockReason(enrollment.getRiskNotes())
            .lastWarningSentAt(null).build();
    }

    private String toDisplayStatus(String status) {
        if (status == null) return null;
        return switch (status) {
            case "ABSENT_UNEXCUSED" -> "ABSENT";
            case "ABSENT_EXCUSED" -> "EXCUSED";
            case "LEFT_EARLY" -> "LATE";
            default -> status;
        };
    }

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
