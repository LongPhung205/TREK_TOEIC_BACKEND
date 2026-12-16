package com.phungvanlong.trektoeic.schedule.mapper;

import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassScheduleItemRequest;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassScheduleResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassSummaryResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.PreviewScheduleResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.SkippedHolidayDto;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassKpiStatsResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableTeacherDto;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableClassroomDto;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Mapper for ScheduledSession, ClassSchedule, and ClassSummary entities.
 */
@Component
public class ScheduleMapper {

    public SkippedHolidayDto toSkippedHoliday(LocalDate date, String holidayName, String reason) {
        return SkippedHolidayDto.builder().date(date).holidayName(holidayName).reason(reason).build();
    }

    public PreviewScheduleResponse toPreviewResponse(int totalSessions, LocalDate startDate,
                                                     LocalDate calculatedEndDate, List<ScheduledSessionResponse> sessions,
                                                     List<SkippedHolidayDto> skippedHolidays) {
        return PreviewScheduleResponse.builder().totalSessions(totalSessions).startDate(startDate)
            .calculatedEndDate(calculatedEndDate).sessions(sessions).skippedHolidays(skippedHolidays).build();
    }

    public ClassKpiStatsResponse toClassKpiStats(long totalClasses, long openClasses,
                                                 long inProgressClasses, long totalStudents) {
        return ClassKpiStatsResponse.builder().totalClasses(totalClasses).openClasses(openClasses)
            .inProgressClasses(inProgressClasses).totalStudents(totalStudents).build();
    }

    public AvailableTeacherDto toAvailableTeacher(Account teacher) {
        return AvailableTeacherDto.builder().id(teacher.getId())
            .fullName(teacher.getUserProfile() != null ? teacher.getUserProfile().getFullName() : teacher.getEmail())
            .email(teacher.getEmail()).phone(teacher.getPhoneNumber()).build();
    }

    public AvailableClassroomDto toAvailableClassroom(Classroom room) {
        return AvailableClassroomDto.builder().id(room.getId()).code(room.getCode()).campus(room.getCampus())
            .capacity(room.getCapacity()).roomType(room.getRoomType()).build();
    }

    public ScheduledSessionResponse toSessionResponse(ScheduledSession session) {
        if (session == null) {
            return null;
        }

        String teacherName = null;
        if (session.getTeacher() != null) {
            teacherName = session.getTeacher().getUserProfile() != null
                ? session.getTeacher().getUserProfile().getFullName()
                : session.getTeacher().getEmail();
        }

        String originalTeacherName = null;
        if (session.getOriginalTeacher() != null) {
            originalTeacherName = session.getOriginalTeacher().getUserProfile() != null
                ? session.getOriginalTeacher().getUserProfile().getFullName()
                : session.getOriginalTeacher().getEmail();
        }

        Long classId = null;
        String classCode = null;
        String className = null;
        String courseName = null;
        var learningFormat = session.getCourseClass() != null ? session.getCourseClass().getLearningFormat() : null;

        if (session.getCourseClass() != null) {
            classId = session.getCourseClass().getId();
            classCode = session.getCourseClass().getClassCode();
            className = session.getCourseClass().getClassName();
            if (session.getCourseClass().getCourse() != null) {
                courseName = session.getCourseClass().getCourse().getCourseName();
            }
        }

        Long classroomId = session.getClassroom() != null ? session.getClassroom().getId() : null;
        String classroomCode = session.getClassroom() != null ? session.getClassroom().getCode() : null;
        String classroomCampus = session.getClassroom() != null ? session.getClassroom().getCampus() : null;

        Long teacherId = session.getTeacher() != null ? session.getTeacher().getId() : null;
        Long originalTeacherId = session.getOriginalTeacher() != null ? session.getOriginalTeacher().getId() : null;

        return ScheduledSessionResponse.builder()
            .id(session.getId())
            .classId(classId)
            .classCode(classCode)
            .className(className)
            .courseName(courseName)
            .learningFormat(learningFormat)
            .sessionNumber(session.getSessionNumber())
            .sessionDate(session.getSessionDate())
            .startTime(session.getStartTime())
            .endTime(session.getEndTime())
            .classroomId(classroomId)
            .classroomCode(classroomCode)
            .classroomCampus(classroomCampus)
            .teacherId(teacherId)
            .teacherName(teacherName)
            .isSubstitute(session.getIsSubstitute())
            .originalTeacherId(originalTeacherId)
            .originalTeacherName(originalTeacherName)
            .sessionType(session.getSessionType())
            .status(session.getStatus())
            .livekitRoomName(session.getLivekitRoomName())
            .note(session.getNote())
            .build();
    }

    public ClassScheduleResponse toScheduleResponse(ClassSchedule schedule) {
        if (schedule == null) {
            return null;
        }

        Long classroomId = schedule.getDefaultClassroom() != null ? schedule.getDefaultClassroom().getId() : null;
        String classroomCode = schedule.getDefaultClassroom() != null ? schedule.getDefaultClassroom().getCode() : null;
        String classroomCampus = schedule.getDefaultClassroom() != null ? schedule.getDefaultClassroom().getCampus() : null;

        return ClassScheduleResponse.builder()
            .id(schedule.getId())
            .dayOfWeek(schedule.getDayOfWeek())
            .startTime(schedule.getStartTime())
            .endTime(schedule.getEndTime())
            .classroomId(classroomId)
            .classroomCode(classroomCode)
            .classroomCampus(classroomCampus)
            .build();
    }

    public ClassScheduleResponse toScheduleResponse(Integer dayOfWeek,
                                                    java.time.LocalTime startTime, java.time.LocalTime endTime) {
        return ClassScheduleResponse.builder().dayOfWeek(dayOfWeek).startTime(startTime).endTime(endTime).build();
    }

    public ClassSchedule toScheduleEntity(CourseClass courseClass, ClassScheduleItemRequest item, Classroom classroom) {
        if (item == null) {
            return null;
        }

        return ClassSchedule.builder()
            .courseClass(courseClass)
            .dayOfWeek(item.getDayOfWeek())
            .startTime(item.getStartTime())
            .endTime(item.getEndTime())
            .defaultClassroom(classroom)
            .build();
    }

    public ClassSummaryResponse toClassSummaryResponse(
        CourseClass c,
        long completedSessions,
        LocalDate firstSessionDate,
        List<ClassScheduleResponse> scheduleResponses
    ) {
        if (c == null) {
            return null;
        }

        int max = c.getMaxStudents() != null ? c.getMaxStudents() : 0;
        int current = c.getCurrentStudents() != null ? c.getCurrentStudents() : 0;
        int remaining = Math.max(0, max - current);
        double occupancy = max > 0 ? (double) current / max * 100.0 : 0.0;

        String teacherName = null;
        if (c.getTeacher() != null) {
            teacherName = c.getTeacher().getUserProfile() != null
                ? c.getTeacher().getUserProfile().getFullName()
                : c.getTeacher().getEmail();
        }

        int totalSessions = (c.getCourse() != null && c.getCourse().getTotalSessions() != null)
            ? c.getCourse().getTotalSessions()
            : 24;

        String bannerUrl = (c.getBannerUrl() != null && !c.getBannerUrl().isBlank())
            ? c.getBannerUrl()
            : (c.getCourse() != null ? c.getCourse().getBannerUrl() : null);

        Long courseId = c.getCourse() != null ? c.getCourse().getId() : null;
        String courseCode = c.getCourse() != null ? c.getCourse().getCourseCode() : null;
        String courseName = c.getCourse() != null ? c.getCourse().getCourseName() : null;
        String courseNameEn = c.getCourse() != null ? c.getCourse().getCourseNameEn() : null;

        return ClassSummaryResponse.builder()
            .id(c.getId())
            .courseId(courseId)
            .courseCode(courseCode)
            .courseName(courseName)
            .courseNameEn(courseNameEn)
            .classCode(c.getClassCode())
            .className(c.getClassName())
            .classNameEn(c.getClassNameEn())
            .learningFormat(c.getLearningFormat())
            .scheduleText(c.getScheduleText())
            .roomOrLink(c.getRoomOrLink())
            .bannerUrl(bannerUrl)
            .startDate(c.getStartDate())
            .firstSessionDate(firstSessionDate)
            .endDate(c.getEndDate())
            .maxStudents(max)
            .currentStudents(current)
            .remainingSeats(remaining)
            .occupancyRate(Math.round(occupancy * 10.0) / 10.0)
            .status(c.getStatus())
            .teacherId(c.getTeacherId())
            .teacherName(teacherName)
            .completedSessions((int) completedSessions)
            .totalSessions(totalSessions)
            .schedules(scheduleResponses != null ? scheduleResponses : new ArrayList<>())
            .build();
    }
}
