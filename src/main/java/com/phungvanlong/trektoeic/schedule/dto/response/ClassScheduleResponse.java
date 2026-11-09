package com.phungvanlong.trektoeic.schedule.dto.response;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassScheduleResponse {

    private Long id;
    private Integer dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private Long classroomId;
    private String classroomCode;
    private String classroomCampus;
}
