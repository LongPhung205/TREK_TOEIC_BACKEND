package com.phungvanlong.trektoeic.attendance.mapper;

import com.phungvanlong.trektoeic.attendance.dto.response.AtRiskStudentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAuditEntryResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceOverviewResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceSessionDataResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassAttendanceItemResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassRosterResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.SessionAttendanceOverviewResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.StudentRosterItemResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceAdjustment;
import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendanceAudit;
import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import com.phungvanlong.trektoeic.attendance.enums.ShiftStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftType;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper(componentModel = "spring")
public interface AttendanceMapper {

    @Mapping(target = "academicStatusDescription", expression = "java(enrollment.getAcademicStatus() != null ? enrollment.getAcademicStatus().getDescription() : \"\")")
    @Mapping(target = "riskWarningDescription", expression = "java(enrollment.getRiskWarningLevel() != null ? enrollment.getRiskWarningLevel().getDescription() : \"\")")
    @Mapping(target = "attendedSessionsCount", source = "attendedCount")
    @Mapping(target = "absentSessionsCount", source = "absentCount")
    @Mapping(target = "isAtRisk", source = "atRisk")
    StudentRosterItemResponse toStudentRosterItem(CourseEnrollment enrollment, Long studentId,
                                                 long attendedCount, long absentCount, boolean atRisk);

    @Mapping(target = "classId", source = "courseClass.id")
    @Mapping(target = "classCode", source = "courseClass.classCode")
    @Mapping(target = "className", source = "courseClass.className")
    @Mapping(target = "courseName", expression = "java(courseClass.getCourse() != null ? courseClass.getCourse().getCourseName() : \"\")")
    @Mapping(target = "averageAttendanceRate", source = "averageRate")
    ClassRosterResponse toClassRosterResponse(CourseClass courseClass, int totalSessions, long completedSessions,
                                              int totalStudents, double averageRate, long atRiskCount,
                                              List<StudentRosterItemResponse> students);

    ClassAttendanceItemResponse toClassAttendanceItem(Long id, Long classId, Integer sessionNumber, Long studentId,
                                                      String studentName, String studentEmail, String status,
                                                      String attendanceType, String note, LocalDateTime markedAt);

    @Mapping(target = "courseClassId", source = "classId")
    @Mapping(target = "totalStudents", expression = "java(items == null ? 0 : items.size())")
    @Mapping(target = "presentCount", source = "present")
    @Mapping(target = "absentCount", source = "absent")
    @Mapping(target = "excusedCount", source = "excused")
    @Mapping(target = "lateCount", source = "late")
    @Mapping(target = "attendances", source = "items")
    AttendanceSessionDataResponse toSessionData(Long classId, Integer sessionNumber,
                                                List<ClassAttendanceItemResponse> items,
                                                int present, int absent, int excused, int late);

    @Mapping(target = "markedStudentCount", source = "markedCount")
    @Mapping(target = "attendanceRatePercent", source = "attendanceRate")
    SessionAttendanceOverviewResponse toSessionOverview(Integer sessionNumber, LocalDate sessionDate,
                                                        int totalStudents, int markedCount, int present, int late,
                                                        int absent, int excused, double attendanceRate,
                                                        boolean attendanceMarked);

    @Mapping(target = "courseClassId", source = "classId")
    @Mapping(target = "markedSessionCount", source = "markedSessions")
    @Mapping(target = "totalPresentCount", source = "totalPresent")
    @Mapping(target = "totalLateCount", source = "totalLate")
    @Mapping(target = "totalAbsentCount", source = "totalAbsent")
    @Mapping(target = "totalExcusedCount", source = "totalExcused")
    @Mapping(target = "averageAttendanceRatePercent", source = "averageRate")
    AttendanceOverviewResponse toAttendanceOverview(Long classId, int totalStudents, int totalSessions,
                                                    int markedSessions, int totalPresent, int totalLate,
                                                    int totalAbsent, int totalExcused, double averageRate,
                                                    List<SessionAttendanceOverviewResponse> sessions);

    @Mapping(target = "attendanceId", source = "audit.attendance.id")
    @Mapping(target = "studentId", source = "audit.student.id")
    @Mapping(target = "studentName", source = "studentName")
    @Mapping(target = "actorId", source = "audit.actor.id")
    @Mapping(target = "actorName", source = "actorName")
    @Mapping(target = "actorEmail", source = "audit.actor.email")
    @Mapping(target = "sessionNumber", source = "audit.sessionOrder")
    @Mapping(target = "previousStatus", expression = "java(toDisplayStatus(audit.getPreviousStatus()))")
    @Mapping(target = "newStatus", expression = "java(toDisplayStatus(audit.getNewStatus()))")
    @Mapping(target = "previousNote", source = "audit.previousNotes")
    @Mapping(target = "newNote", source = "audit.newNotes")
    AttendanceAuditEntryResponse toAuditEntry(ClassAttendanceAudit audit, String studentName, String actorName);

    @Mapping(target = "courseClassId", source = "classId")
    @Mapping(target = "classCode", source = "classCode")
    @Mapping(target = "className", source = "className")
    @Mapping(target = "attendanceRatePercent", source = "rate")
    @Mapping(target = "consecutiveAbsences", source = "consecutiveAbsences")
    @Mapping(target = "totalAbsences", source = "totalAbsences")
    @Mapping(target = "isLocked", source = "locked")
    @Mapping(target = "lockReason", source = "enrollment.riskNotes")
    @Mapping(target = "lastWarningSentAt", ignore = true)
    AtRiskStudentResponse toAtRiskStudentResponse(CourseEnrollment enrollment, Long studentId, Long classId,
                                                  String classCode, String className, double rate,
                                                  int consecutiveAbsences, int totalAbsences,
                                                  String academicStatus, String riskLevel, boolean locked,
                                                  LocalDateTime lockedAt);

    @Mapping(target = "shiftId", source = "shift.id")
    @Mapping(target = "shiftCode", source = "shift.shiftCode")
    @Mapping(target = "teacherId", source = "teacher.id")
    @Mapping(target = "teacherName", expression = "java(displayName(r.getTeacher()))")
    @Mapping(target = "campusId", source = "campus.id")
    @Mapping(target = "campusName", source = "campus.name")
    @Mapping(target = "checkInPasskeyNickname", source = "checkInCredential.credentialNickname")
    @Mapping(target = "checkOutPasskeyNickname", source = "checkOutCredential.credentialNickname")
    AttendanceRecordDetailResponse toRecordDetailResponse(AttendanceRecord r);

    @Mapping(target = "attendanceId", source = "attendance.id")
    @Mapping(target = "shiftId", source = "shift.id")
    @Mapping(target = "shiftCode", source = "shift.shiftCode")
    @Mapping(target = "teacherId", source = "teacher.id")
    @Mapping(target = "teacherName", expression = "java(displayName(a.getTeacher()))")
    @Mapping(target = "reviewedByName", expression = "java(displayName(a.getReviewedBy()))")
    AttendanceAdjustmentResponse toAdjustmentResponse(AttendanceAdjustment a);

    @Mapping(target = "id", source = "s.id")
    @Mapping(target = "shiftCode", source = "s.shiftCode")
    @Mapping(target = "teacherId", source = "s.teacher.id")
    @Mapping(target = "teacherName", expression = "java(displayName(s.getTeacher()))")
    @Mapping(target = "campusId", source = "s.campus.id")
    @Mapping(target = "campusName", source = "s.campus.name")
    @Mapping(target = "campusLatitude", source = "s.campus.latitude")
    @Mapping(target = "campusLongitude", source = "s.campus.longitude")
    @Mapping(target = "geofenceRadiusMeters", expression = "java(s.getCampus() != null ? s.getCampus().getGeofenceRadiusMeters() : 50)")
    @Mapping(target = "allowedWifiSsid", source = "s.campus.allowedWifiSsid")
    @Mapping(target = "isNetworkEnforced", expression = "java(s.getCampus() != null && Boolean.TRUE.equals(s.getCampus().getIsNetworkEnforced()))")
    @Mapping(target = "classSessionId", source = "s.classSession.id")
    @Mapping(target = "sessionNumber", source = "s.classSession.sessionNumber")
    @Mapping(target = "classId", source = "s.classSession.courseClass.id")
    @Mapping(target = "classCode", source = "s.classSession.courseClass.classCode")
    @Mapping(target = "className", source = "s.classSession.courseClass.className")
    @Mapping(target = "livekitRoomName", source = "s.classSession.livekitRoomName")
    @Mapping(target = "attendanceRecord", source = "recordResp")
    TeachingShiftResponse toShiftResponse(TeachingShift s, AttendanceRecordDetailResponse recordResp);

    TeachingShiftResponse toScheduledShiftResponse(Long id, String shiftCode, Long teacherId, String teacherName,
                                                   Long campusId, String campusName, String roomName,
                                                   LocalDateTime scheduledStartTime, LocalDateTime scheduledEndTime,
                                                   ShiftType shiftType, ShiftStatus shiftStatus, Long classSessionId,
                                                   Long classId, String classCode, String className,
                                                   Integer sessionNumber);

    @Mapping(target = "classId", source = "courseClass.id")
    @Mapping(target = "studentId", source = "student.id")
    @Mapping(target = "studentName", source = "student.email")
    @Mapping(target = "studentEmail", source = "student.email")
    @Mapping(target = "statusDescription", expression = "java(entity.getStatus() != null ? entity.getStatus().getDescription() : \"\")")
    @Mapping(target = "recordedById", source = "recordedBy.id")
    @Mapping(target = "recordedByName", expression = "java(entity.getRecordedBy() != null ? entity.getRecordedBy().getEmail() : \"Hệ thống\")")
    AttendanceRecordResponse toAttendanceResponse(ClassAttendance entity);

    default String displayName(Account account) {
        if (account == null) return null;
        return account.getUserProfile() != null
                ? account.getUserProfile().getFullName() : account.getEmail();
    }

    default String toDisplayStatus(String status) {
        if (status == null) return null;
        return switch (status) {
            case "ABSENT_UNEXCUSED" -> "ABSENT";
            case "ABSENT_EXCUSED" -> "EXCUSED";
            case "LEFT_EARLY" -> "LATE";
            default -> status;
        };
    }
}
