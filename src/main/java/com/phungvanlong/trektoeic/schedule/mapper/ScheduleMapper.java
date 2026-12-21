package com.phungvanlong.trektoeic.schedule.mapper;

import com.phungvanlong.trektoeic.schedule.dto.response.AvailableClassroomDto;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableTeacherDto;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassKpiStatsResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassScheduleResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassSummaryResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.PreviewScheduleResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.SkippedHolidayDto;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassScheduleItemRequest;
import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ScheduleMapper {

    SkippedHolidayDto toSkippedHoliday(LocalDate date, String holidayName, String reason);
    PreviewScheduleResponse toPreviewResponse(int totalSessions, LocalDate startDate, LocalDate calculatedEndDate,
                                              List<ScheduledSessionResponse> sessions,
                                              List<SkippedHolidayDto> skippedHolidays);
    ClassKpiStatsResponse toClassKpiStats(long totalClasses, long openClasses,
                                         long inProgressClasses, long totalStudents);

    @Mapping(target = "fullName", expression = "java(displayName(teacher))")
    @Mapping(target = "phone", source = "phoneNumber")
    AvailableTeacherDto toAvailableTeacher(Account teacher);

    AvailableClassroomDto toAvailableClassroom(Classroom room);

    @Mapping(target = "classId", source = "courseClass.id")
    @Mapping(target = "classCode", source = "courseClass.classCode")
    @Mapping(target = "className", source = "courseClass.className")
    @Mapping(target = "courseName", source = "courseClass.course.courseName")
    @Mapping(target = "learningFormat", source = "courseClass.learningFormat")
    @Mapping(target = "classroomId", source = "classroom.id")
    @Mapping(target = "classroomCode", source = "classroom.code")
    @Mapping(target = "classroomCampus", source = "classroom.campus")
    @Mapping(target = "teacherId", source = "teacher.id")
    @Mapping(target = "teacherName", expression = "java(displayName(session.getTeacher()))")
    @Mapping(target = "originalTeacherId", source = "originalTeacher.id")
    @Mapping(target = "originalTeacherName", expression = "java(displayName(session.getOriginalTeacher()))")
    ScheduledSessionResponse toSessionResponse(ScheduledSession session);

    @Mapping(target = "classroomId", source = "defaultClassroom.id")
    @Mapping(target = "classroomCode", source = "defaultClassroom.code")
    @Mapping(target = "classroomCampus", source = "defaultClassroom.campus")
    ClassScheduleResponse toScheduleResponse(ClassSchedule schedule);

    ClassScheduleResponse toScheduleResponse(Integer dayOfWeek, LocalTime startTime, LocalTime endTime);

    @Mapping(target = "courseClass", source = "courseClass")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dayOfWeek", source = "item.dayOfWeek")
    @Mapping(target = "startTime", source = "item.startTime")
    @Mapping(target = "endTime", source = "item.endTime")
    @Mapping(target = "defaultClassroom", source = "classroom")
    ClassSchedule toScheduleEntity(CourseClass courseClass, ClassScheduleItemRequest item, Classroom classroom);

    @Mapping(target = "courseId", source = "c.course.id")
    @Mapping(target = "courseCode", source = "c.course.courseCode")
    @Mapping(target = "courseName", source = "c.course.courseName")
    @Mapping(target = "courseNameEn", source = "c.course.courseNameEn")
    @Mapping(target = "bannerUrl", expression = "java(resolveBanner(c))")
    @Mapping(target = "maxStudents", expression = "java(safeInt(c.getMaxStudents()))")
    @Mapping(target = "currentStudents", expression = "java(safeInt(c.getCurrentStudents()))")
    @Mapping(target = "remainingSeats", expression = "java(Math.max(0, safeInt(c.getMaxStudents()) - safeInt(c.getCurrentStudents())))")
    @Mapping(target = "occupancyRate", expression = "java(occupancy(c))")
    @Mapping(target = "teacherName", expression = "java(displayName(c.getTeacher()))")
    @Mapping(target = "completedSessions", expression = "java((int) completedSessions)")
    @Mapping(target = "totalSessions", expression = "java(totalSessions(c))")
    @Mapping(target = "schedules", expression = "java(scheduleResponses != null ? scheduleResponses : new ArrayList<>())")
    ClassSummaryResponse toClassSummaryResponse(CourseClass c, long completedSessions, LocalDate firstSessionDate,
                                                List<ClassScheduleResponse> scheduleResponses);

    default String displayName(Account account) {
        if (account == null) return null;
        return account.getUserProfile() != null
                ? account.getUserProfile().getFullName() : account.getEmail();
    }
    default int safeInt(Integer value) { return value == null ? 0 : value; }
    default double occupancy(CourseClass courseClass) {
        int max = safeInt(courseClass.getMaxStudents());
        return max > 0 ? Math.round((safeInt(courseClass.getCurrentStudents()) * 1000.0) / max) / 10.0 : 0.0;
    }
    default int totalSessions(CourseClass courseClass) {
        Integer total = courseClass.getCourse() != null ? courseClass.getCourse().getTotalSessions() : null;
        return total != null ? total : 24;
    }
    default String resolveBanner(CourseClass courseClass) {
        return courseClass.getBannerUrl() != null && !courseClass.getBannerUrl().isBlank()
                ? courseClass.getBannerUrl()
                : courseClass.getCourse() != null ? courseClass.getCourse().getBannerUrl() : null;
    }
}
