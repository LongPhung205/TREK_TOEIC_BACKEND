package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.*;
import com.phungvanlong.trektoeic.attendance.enums.ShiftStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeachingShiftResponse {

    private Long id;
    private String shiftCode;
    private Long teacherId;
    private String teacherName;
    private Long campusId;
    private String campusName;
    private String roomName;
    private LocalDateTime scheduledStartTime;
    private LocalDateTime scheduledEndTime;
    private ShiftType shiftType;
    private ShiftStatus shiftStatus;
    private Double campusLatitude;
    private Double campusLongitude;
    private Integer geofenceRadiusMeters;
    private String allowedWifiSsid;
    private Boolean isNetworkEnforced;
    private Long classSessionId;
    private Long classId;
    private String classCode;
    private String className;
    private Integer sessionNumber;
    private String livekitRoomName;
    private AttendanceRecordDetailResponse attendanceRecord;
}
