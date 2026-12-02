package com.phungvanlong.trektoeic.schedule.service;

import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.course.dto.request.CreateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateClassRequest;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassFilterRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassScheduleItemRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.PreviewScheduleRequest;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassKpiStatsResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassSummaryResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.PreviewScheduleResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Service to manage class rosters, schedule templates, and automated session progression.
 */
public interface ClassSessionSchedulerService {

    List<ScheduledSession> generatePreviewSessions(CourseClass courseClass, List<ClassSchedule> schedules, int totalSessions);

    List<ScheduledSession> generateAndPersistSessions(Long classId, List<ClassSchedule> schedules);

    PreviewScheduleResponse previewSchedule(PreviewScheduleRequest request);

    List<ScheduledSessionResponse> getClassSessions(Long classId);

    ClassKpiStatsResponse getClassKpiStats();

    PageResponse<ClassSummaryResponse> getClassList(ClassFilterRequest filter, Pageable pageable);

    ClassSummaryResponse getClassSummary(Long classId);

    ClassSummaryResponse createClassWithSchedule(CreateClassRequest request);

    String getNextClassCode(Long courseId);

    Long resolveDefaultClassroomId(String roomOrLink);

    List<ClassScheduleItemRequest> parseScheduleTextToItems(String text, Long defaultClassroomId);

    List<ScheduledSession> generateSessionsForClass(Long classId, List<ClassScheduleItemRequest> scheduleItems);

    ClassSummaryResponse updateClassWithSchedule(Long classId, UpdateClassRequest request);

    void updateClassStatus(Long classId, ClassStatus status);

    void deleteClass(Long classId);

    int autoTransitionStartedClasses();
}
