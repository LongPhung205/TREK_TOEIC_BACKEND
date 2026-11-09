package com.phungvanlong.trektoeic.timetable.service;

import com.phungvanlong.trektoeic.timetable.dto.TimetableGridResponse;

import java.time.LocalDate;

public interface TimetableService {

    TimetableGridResponse getWeeklyTimetable(String campus, LocalDate dateInWeek);

    byte[] exportWeeklyTimetableExcel(String campus, LocalDate dateInWeek);
}
