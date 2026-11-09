package com.phungvanlong.trektoeic.timetable.dto;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimetableGridResponse {
    private LocalDate weekStartDate;
    private LocalDate weekEndDate;
    private List<LocalDate> weekDates;
    private String selectedCampus;
    private Integer totalRooms;
    private Integer totalSessionsInWeek;
    private Double averageUtilizationRate;
    @Builder.Default
    private List<TimetableRoomRowDto> rows = new ArrayList<>();
}
