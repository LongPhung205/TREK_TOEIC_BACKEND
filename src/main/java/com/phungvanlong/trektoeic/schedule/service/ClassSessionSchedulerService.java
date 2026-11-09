package com.phungvanlong.trektoeic.schedule.service;

import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;

import java.util.List;

/**
 * Service to automatically generate scheduled sessions for a class while skipping holidays.
 */
public interface ClassSessionSchedulerService {

    /**
     * In-memory generation of scheduled sessions for simulation or validation.
     *
     * @param courseClass   the course class entity
     * @param schedules     the weekly schedule templates
     * @param totalSessions total sessions dynamically fetched from Course.totalSessions
     * @return generated list of ScheduledSession objects
     */
    List<ScheduledSession> generatePreviewSessions(CourseClass courseClass, List<ClassSchedule> schedules, int totalSessions);

    /**
     * Generates and persists the weekly schedules and scheduled sessions in the database.
     * Automatically updates the class end_date to the date of the last session.
     *
     * @param classId   ID of the CourseClass
     * @param schedules the weekly schedules to configure
     * @return list of saved ScheduledSession entities
     */
    List<ScheduledSession> generateAndPersistSessions(Long classId, List<ClassSchedule> schedules);
}
