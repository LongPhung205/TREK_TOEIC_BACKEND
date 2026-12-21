package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.*;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import com.phungvanlong.trektoeic.attendance.enums.GpsStatus;
import com.phungvanlong.trektoeic.attendance.enums.NetworkStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceRecordDetailResponse {

    private Long id;
    private Long shiftId;
    private String shiftCode;
    private Long teacherId;
    private String teacherName;
    private Long campusId;
    private String campusName;

    // Check-in
    private LocalDateTime checkInTime;
    private Double checkInLat;
    private Double checkInLng;
    private Double checkInDistanceMeters;
    private String checkInIp;
    private String checkInPasskeyNickname;
    private boolean checkInUserVerified;

    // Check-out
    private LocalDateTime checkOutTime;
    private Double checkOutLat;
    private Double checkOutLng;
    private Double checkOutDistanceMeters;
    private String checkOutIp;
    private String checkOutPasskeyNickname;

    // Statuses
    private GpsStatus gpsStatus;
    private NetworkStatus networkStatus;
    private AttendanceRecordStatus attendanceStatus;
    private BigDecimal actualTeachingHours;
    private String note;
}
