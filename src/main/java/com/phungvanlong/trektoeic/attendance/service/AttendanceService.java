package com.phungvanlong.trektoeic.attendance.service;

import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceSessionRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SendWarningAlertRequest;
import com.phungvanlong.trektoeic.attendance.dto.response.AtRiskStudentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAuditEntryResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceOverviewResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceSessionDataResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassRosterResponse;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;

import java.util.List;

public interface AttendanceService {

    List<AttendanceRecordResponse> getSessionAttendance(Long classId, Integer sessionOrder);

    List<AttendanceRecordResponse> recordAttendance(Long classId, Long teacherAccountId, RecordAttendanceRequest request);

    ClassRosterResponse getClassRoster(Long classId);

    void sendWarningAlert(Long classId, Long studentId, SendWarningAlertRequest request);

    void updateStudentAcademicStatus(Long classId, Long studentId, AcademicStatus newStatus, String notes);

    AttendanceSessionDataResponse getAttendanceSessionData(Long classId, Integer sessionNumber);

    AttendanceSessionDataResponse recordSessionAttendance(Long classId, Long teacherAccountId, RecordAttendanceSessionRequest request);

    List<AttendanceAuditEntryResponse> getAttendanceAuditHistory(Long classId, Integer sessionNumber);

    List<Integer> getMarkedAttendanceSessionNumbers(Long classId);

    AttendanceOverviewResponse getAttendanceOverview(Long classId);

    List<AtRiskStudentResponse> getAtRiskStudents(Long classId);

    byte[] exportAttendanceCsv(Long classId);
}
