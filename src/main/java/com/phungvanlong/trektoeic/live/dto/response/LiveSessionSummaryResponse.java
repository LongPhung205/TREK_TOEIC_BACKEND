package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveSessionSummaryResponse {

    private Long sessionId;
    private Long roomId;
    private Integer sessionNumber;
    private Long classId;
    private String classCode;
    private String className;
    private LocalDate sessionDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Long teacherId;
    private String teacherName;
    private String sessionStatus;
    private Boolean isRecording;
    private Integer totalEnrolled;
    private Integer presentCount;
    private Integer lateCount;
    private Integer leftEarlyCount;
    private Integer absentCount;
    private Double attendanceRate;
    private List<LiveParticipantAuditItemResponse> participants;
    private List<RoomRecordingResponse> recordings;
}
