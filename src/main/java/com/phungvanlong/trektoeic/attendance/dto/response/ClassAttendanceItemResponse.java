package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassAttendanceItemResponse {

    private Long id;
    private Long courseClassId;
    private Integer sessionNumber;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private String status; // 'PRESENT', 'ABSENT', 'EXCUSED', 'LATE'
    private String note;
    private LocalDateTime markedAt;
}
