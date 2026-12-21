package com.phungvanlong.trektoeic.timetable.dto;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimetableSessionDto {
    private Long sessionId;
    private Long classId;
    private String classCode;
    private String className;
    private String courseCode;
    private String courseName;
    private Integer sessionNumber;
    private LocalDate sessionDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Long classroomId;
    private String classroomCode;
    private String campus;
    private Long teacherId;
    private String teacherName;
    private Boolean isSubstitute;
    private SessionStatus status;
    private SessionType sessionType;
    private String livekitRoomName;
    private Integer currentStudents;
    private Integer maxStudents;
}
