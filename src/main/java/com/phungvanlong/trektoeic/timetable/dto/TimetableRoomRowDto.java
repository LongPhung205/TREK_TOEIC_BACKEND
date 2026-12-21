package com.phungvanlong.trektoeic.timetable.dto;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimetableRoomRowDto {
    private Long classroomId;
    private String classroomCode;
    private String campus;
    private Integer capacity;
    private RoomType roomType;
    private ClassroomStatus status;
    private Integer totalSessionsInWeek;
    private Double roomUtilizationRate; // % based on 21 theoretical weekly shift slots
    @Builder.Default
    private List<TimetableDailyCellDto> cells = new ArrayList<>();
}
