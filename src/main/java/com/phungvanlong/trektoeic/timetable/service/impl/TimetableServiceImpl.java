package com.phungvanlong.trektoeic.timetable.service.impl;

import lombok.*;
import com.phungvanlong.trektoeic.timetable.dto.TimetableGridResponse;
import com.phungvanlong.trektoeic.timetable.dto.TimetableRoomRowDto;
import com.phungvanlong.trektoeic.timetable.dto.TimetableSessionDto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.timetable.service.TimetableExcelExportService;
import com.phungvanlong.trektoeic.timetable.service.TimetableService;
import com.phungvanlong.trektoeic.timetable.mapper.TimetableMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class TimetableServiceImpl implements TimetableService {

    private final ClassroomRepository classroomRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final TimetableExcelExportService excelExportService;
    private final TimetableMapper timetableMapper;

    private static final String[] VIETNAMESE_DAY_LABELS = {
        "", "", "Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật"
    };

    @Override
    public TimetableGridResponse getWeeklyTimetable(String campus, LocalDate dateInWeek) {
        LocalDate target = dateInWeek != null ? dateInWeek : LocalDate.now();
        LocalDate weekStartDate = target.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEndDate = weekStartDate.plusDays(6);

        List<LocalDate> weekDates = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            weekDates.add(weekStartDate.plusDays(i));
        }

        // Fetch classrooms
        List<Classroom> classrooms;
        if (campus != null) {
            classrooms = classroomRepository.findByCampusAndIsDeletedFalseOrderByCodeAsc(campus);
        } else {
            classrooms = classroomRepository.findByIsDeletedFalseOrderByCampusAscCodeAsc();
        }

        // Fetch scheduled sessions for the week
        List<ScheduledSession> sessions = scheduledSessionRepository.findWeeklySessionsWithDetails(
            weekStartDate, weekEndDate, campus
        );

        // Group sessions by classroom ID and by session date
        Map<Long, Map<LocalDate, List<ScheduledSession>>> roomSessionsMap = new HashMap<>();
        List<ScheduledSession> onlineSessions = new ArrayList<>();

        for (ScheduledSession s : sessions) {
            if (s.getClassroom() != null) {
                Long rId = s.getClassroom().getId();
                roomSessionsMap
                    .computeIfAbsent(rId, k -> new HashMap<>())
                    .computeIfAbsent(s.getSessionDate(), k -> new ArrayList<>())
                    .add(s);
            } else {
                onlineSessions.add(s);
            }
        }

        List<TimetableRoomRowDto> rows = new ArrayList<>();
        int totalSessionsCount = 0;

        for (Classroom room : classrooms) {
            TimetableRoomRowDto row = timetableMapper.toRoomRow(room);

            int roomSessionCount = 0;
            Map<LocalDate, List<ScheduledSession>> dailyMap = roomSessionsMap.getOrDefault(room.getId(), Collections.emptyMap());

            for (LocalDate date : weekDates) {
                int dow = date.getDayOfWeek().getValue() + 1; // 2..8
                String dowLabel = (dow >= 2 && dow <= 8) ? VIETNAMESE_DAY_LABELS[dow] : "";

                List<ScheduledSession> daySessions = dailyMap.getOrDefault(date, Collections.emptyList());
                roomSessionCount += daySessions.size();

                List<TimetableSessionDto> sessionDtos = daySessions.stream()
                    .map(this::mapToSessionDto)
                    .collect(Collectors.toList());

                row.getCells().add(timetableMapper.toDailyCell(date, dow, dowLabel, sessionDtos));
            }

            row.setTotalSessionsInWeek(roomSessionCount);
            // 21 slots per week (3 shifts per day * 7 days)
            double rate = Math.min(100.0, (roomSessionCount / 21.0) * 100.0);
            row.setRoomUtilizationRate(Math.round(rate * 10.0) / 10.0);

            rows.add(row);
            totalSessionsCount += roomSessionCount;
        }

        // If there are online sessions and campus filter is null or HYBRID/ONLINE
        if (!onlineSessions.isEmpty() && campus == null) {
            TimetableRoomRowDto onlineRow = timetableMapper.toOnlineRow();

            int onlineCount = 0;
            Map<LocalDate, List<ScheduledSession>> onlineDailyMap = onlineSessions.stream()
                .collect(Collectors.groupingBy(ScheduledSession::getSessionDate));

            for (LocalDate date : weekDates) {
                int dow = date.getDayOfWeek().getValue() + 1;
                String dowLabel = (dow >= 2 && dow <= 8) ? VIETNAMESE_DAY_LABELS[dow] : "";

                List<ScheduledSession> daySessions = onlineDailyMap.getOrDefault(date, Collections.emptyList());
                onlineCount += daySessions.size();

                List<TimetableSessionDto> sessionDtos = daySessions.stream()
                    .map(this::mapToSessionDto)
                    .collect(Collectors.toList());

                onlineRow.getCells().add(timetableMapper.toDailyCell(date, dow, dowLabel, sessionDtos));
            }

            onlineRow.setTotalSessionsInWeek(onlineCount);
            onlineRow.setRoomUtilizationRate(100.0);
            rows.add(onlineRow);
            totalSessionsCount += onlineCount;
        }

        double avgRate = rows.isEmpty() ? 0.0 :
            rows.stream().mapToDouble(TimetableRoomRowDto::getRoomUtilizationRate).average().orElse(0.0);

        return timetableMapper.toGrid(weekStartDate, weekEndDate, weekDates, campus, classrooms.size(),
            totalSessionsCount, Math.round(avgRate * 10.0) / 10.0, rows);
    }

    @Override
    public byte[] exportWeeklyTimetableExcel(String campus, LocalDate dateInWeek) {
        TimetableGridResponse grid = getWeeklyTimetable(campus, dateInWeek);
        return excelExportService.exportWeeklyTimetable(grid);
    }

    private TimetableSessionDto mapToSessionDto(ScheduledSession session) {
        String teacherName = null;
        if (session.getTeacher() != null) {
            teacherName = session.getTeacher().getUserProfile() != null && session.getTeacher().getUserProfile().getFullName() != null
                ? session.getTeacher().getUserProfile().getFullName()
                : session.getTeacher().getEmail();
        }

        return timetableMapper.toSession(session, teacherName);
    }
}
