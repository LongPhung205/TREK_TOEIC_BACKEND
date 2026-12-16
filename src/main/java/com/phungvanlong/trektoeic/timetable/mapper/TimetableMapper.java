package com.phungvanlong.trektoeic.timetable.mapper;

import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.timetable.dto.*;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class TimetableMapper {
    public TimetableRoomRowDto toRoomRow(Classroom room) {
        return TimetableRoomRowDto.builder().classroomId(room.getId()).classroomCode(room.getCode())
            .campus(room.getCampus()).capacity(room.getCapacity()).roomType(room.getRoomType())
            .status(room.getStatus()).cells(new ArrayList<>()).build();
    }

    public TimetableRoomRowDto toOnlineRow() {
        return TimetableRoomRowDto.builder().classroomCode("ONLINE-VIRTUAL").campus("ONLINE")
            .capacity(999).roomType(com.phungvanlong.trektoeic.classroom.enums.RoomType.ONLINE)
            .status(com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus.AVAILABLE)
            .cells(new ArrayList<>()).build();
    }

    public TimetableDailyCellDto toDailyCell(LocalDate date, int dayOfWeek, String label,
                                             List<TimetableSessionDto> sessions) {
        return TimetableDailyCellDto.builder().date(date).dayOfWeek(dayOfWeek)
            .dayOfWeekLabel(label).sessions(sessions).build();
    }

    public TimetableGridResponse toGrid(LocalDate weekStart, LocalDate weekEnd, List<LocalDate> dates,
                                        String campus, int totalRooms, int totalSessions, double averageUtilization,
                                        List<TimetableRoomRowDto> rows) {
        return TimetableGridResponse.builder().weekStartDate(weekStart).weekEndDate(weekEnd).weekDates(dates)
            .selectedCampus(campus).totalRooms(totalRooms).totalSessionsInWeek(totalSessions)
            .averageUtilizationRate(averageUtilization).rows(rows).build();
    }

    public TimetableSessionDto toSession(ScheduledSession session, String teacherName) {
        return TimetableSessionDto.builder().sessionId(session.getId())
            .classId(session.getCourseClass().getId()).classCode(session.getCourseClass().getClassCode())
            .className(session.getCourseClass().getClassName())
            .courseCode(session.getCourseClass().getCourse().getCourseCode())
            .courseName(session.getCourseClass().getCourse().getCourseName())
            .sessionNumber(session.getSessionNumber()).sessionDate(session.getSessionDate())
            .startTime(session.getStartTime()).endTime(session.getEndTime())
            .classroomId(session.getClassroom() != null ? session.getClassroom().getId() : null)
            .classroomCode(session.getClassroom() != null ? session.getClassroom().getCode() : "Online")
            .campus(session.getClassroom() != null ? session.getClassroom().getCampus() : null)
            .teacherId(session.getTeacher() != null ? session.getTeacher().getId() : null)
            .teacherName(teacherName).isSubstitute(session.getIsSubstitute()).status(session.getStatus())
            .sessionType(session.getSessionType()).livekitRoomName(session.getLivekitRoomName())
            .currentStudents(session.getCourseClass().getCurrentStudents())
            .maxStudents(session.getCourseClass().getMaxStudents()).build();
    }
}
