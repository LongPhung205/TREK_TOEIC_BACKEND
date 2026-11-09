package com.phungvanlong.trektoeic.schedule.service;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.schedule.dto.request.AssignSubstituteRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.CancelSessionRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.RescheduleSessionRequest;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableClassroomDto;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableTeacherDto;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface SessionCoordinationService {

    List<AvailableTeacherDto> getAvailableTeachersForSession(Long sessionId);

    List<AvailableClassroomDto> getAvailableClassrooms(Campus campus, LocalDate date, LocalTime startTime, LocalTime endTime, Integer minCapacity);

    ScheduledSessionResponse assignSubstitute(Long sessionId, AssignSubstituteRequest request);

    ScheduledSessionResponse rescheduleSession(Long sessionId, RescheduleSessionRequest request);

    ScheduledSessionResponse cancelSession(Long sessionId, CancelSessionRequest request);
}
