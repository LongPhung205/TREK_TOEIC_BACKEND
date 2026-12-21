package com.phungvanlong.trektoeic.timetable.mapper;

import com.phungvanlong.trektoeic.timetable.dto.TimetableDailyCellDto;
import com.phungvanlong.trektoeic.timetable.dto.TimetableGridResponse;
import com.phungvanlong.trektoeic.timetable.dto.TimetableRoomRowDto;
import com.phungvanlong.trektoeic.timetable.dto.TimetableSessionDto;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Mapper(componentModel = "spring")
public interface TimetableMapper {

    @Mapping(target = "classroomId", source = "id")
    @Mapping(target = "classroomCode", source = "code")
    @Mapping(target = "cells", expression = "java(new ArrayList<>())")
    TimetableRoomRowDto toRoomRow(Classroom room);

    default TimetableRoomRowDto toOnlineRow() {
        return TimetableRoomRowDto.builder().classroomCode("ONLINE-VIRTUAL").campus("ONLINE")
                .capacity(999).roomType(RoomType.ONLINE).status(ClassroomStatus.AVAILABLE)
                .cells(new ArrayList<>()).build();
    }

    @Mapping(target = "date", source = "date")
    @Mapping(target = "dayOfWeek", source = "dayOfWeek")
    @Mapping(target = "dayOfWeekLabel", source = "label")
    @Mapping(target = "sessions", source = "sessions")
    TimetableDailyCellDto toDailyCell(LocalDate date, int dayOfWeek, String label, List<TimetableSessionDto> sessions);

    @Mapping(target = "weekStartDate", source = "weekStart")
    @Mapping(target = "weekEndDate", source = "weekEnd")
    @Mapping(target = "weekDates", source = "dates")
    @Mapping(target = "selectedCampus", source = "campus")
    @Mapping(target = "totalRooms", source = "totalRooms")
    @Mapping(target = "totalSessionsInWeek", source = "totalSessions")
    @Mapping(target = "averageUtilizationRate", source = "averageUtilization")
    @Mapping(target = "rows", source = "rows")
    TimetableGridResponse toGrid(LocalDate weekStart, LocalDate weekEnd, List<LocalDate> dates, String campus,
                                 int totalRooms, int totalSessions, double averageUtilization,
                                 List<TimetableRoomRowDto> rows);

    @Mapping(target = "sessionId", source = "session.id")
    @Mapping(target = "classId", source = "session.courseClass.id")
    @Mapping(target = "classCode", source = "session.courseClass.classCode")
    @Mapping(target = "className", source = "session.courseClass.className")
    @Mapping(target = "courseCode", source = "session.courseClass.course.courseCode")
    @Mapping(target = "courseName", source = "session.courseClass.course.courseName")
    @Mapping(target = "classroomId", source = "session.classroom.id")
    @Mapping(target = "classroomCode", expression = "java(session.getClassroom() != null ? session.getClassroom().getCode() : \"Online\")")
    @Mapping(target = "campus", source = "session.classroom.campus")
    @Mapping(target = "teacherId", source = "session.teacher.id")
    @Mapping(target = "teacherName", source = "teacherName")
    @Mapping(target = "currentStudents", source = "session.courseClass.currentStudents")
    @Mapping(target = "maxStudents", source = "session.courseClass.maxStudents")
    TimetableSessionDto toSession(ScheduledSession session, String teacherName);
}
