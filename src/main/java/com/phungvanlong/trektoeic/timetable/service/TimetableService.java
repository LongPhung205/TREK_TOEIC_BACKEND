package com.phungvanlong.trektoeic.timetable.service;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.timetable.dto.TimetableGridResponse;

import java.time.LocalDate;

public interface TimetableService {

    TimetableGridResponse getWeeklyTimetable(Campus campus, LocalDate dateInWeek);

    byte[] exportWeeklyTimetableExcel(Campus campus, LocalDate dateInWeek);
}
