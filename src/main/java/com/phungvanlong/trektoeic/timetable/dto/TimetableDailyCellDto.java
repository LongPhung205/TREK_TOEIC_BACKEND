package com.phungvanlong.trektoeic.timetable.dto;

import lombok.*;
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
public class TimetableDailyCellDto {
    private LocalDate date;
    private Integer dayOfWeek; // 2..8
    private String dayOfWeekLabel; // Thứ 2, Thứ 3, ..., Chủ Nhật
    @Builder.Default
    private List<TimetableSessionDto> sessions = new ArrayList<>();
}
