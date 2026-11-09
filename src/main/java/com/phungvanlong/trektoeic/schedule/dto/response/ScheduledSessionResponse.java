package com.phungvanlong.trektoeic.schedule.dto.response;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduledSessionResponse {

    private Long id;
    private Long classId;
    private String classCode;
    private Integer sessionNumber;
    private LocalDate sessionDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Long classroomId;
    private String classroomCode;
    private Campus classroomCampus;
    private Long teacherId;
    private String teacherName;
    private Boolean isSubstitute;
    private Long originalTeacherId;
    private String originalTeacherName;
    private SessionType sessionType;
    private SessionStatus status;
    private String livekitRoomName;
    private String note;
}
