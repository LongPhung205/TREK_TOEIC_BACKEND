package com.phungvanlong.trektoeic.attendance.service;

import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SendWarningAlertRequest;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassRosterResponse;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;

import java.util.List;

public interface AttendanceService {

    List<AttendanceRecordResponse> getSessionAttendance(Long classId, Integer sessionOrder);

    List<AttendanceRecordResponse> recordAttendance(Long classId, Long teacherAccountId, RecordAttendanceRequest request);

    ClassRosterResponse getClassRoster(Long classId);

    void sendWarningAlert(Long classId, Long studentId, SendWarningAlertRequest request);

    void updateStudentAcademicStatus(Long classId, Long studentId, AcademicStatus newStatus, String notes);
}

