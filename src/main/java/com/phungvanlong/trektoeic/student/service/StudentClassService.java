package com.phungvanlong.trektoeic.student.service;

import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.course.repository.CurriculumLessonRepository;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.dto.response.RoomRecordingResponse;
import com.phungvanlong.trektoeic.live.service.LiveRoomService;
import com.phungvanlong.trektoeic.schedule.mapper.ScheduleMapper;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.student.dto.StudentClassResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudentClassService {
    private final CourseEnrollmentRepository enrollmentRepository;
    private final ScheduledSessionRepository sessionRepository;
    private final ClassAttendanceRepository attendanceRepository;
    private final CurriculumLessonRepository lessonRepository;
    private final LiveRoomRepository liveRoomRepository;
    private final LiveRoomService liveRoomService;
    private final ScheduleMapper scheduleMapper;

    @Transactional(readOnly = true)
    public StudentClassResponse getClassDetails(Long classId) {
        Long studentId = SecurityUtils.getCurrentUserId();
        var enrollment = enrollmentRepository.findFirstByCourseClassIdAndAccountIdAndIsDeletedFalseOrderByCreatedAtDesc(classId, studentId)
                .filter(item -> item.getStatus() == EnrollmentStatus.PAID)
                .orElseThrow(() -> new AppException(ErrorCode.ACCESS_DENIED));
        var courseClass = enrollment.getCourseClass();
        var attendanceBySession = attendanceRepository
                .findByCourseClassIdAndStudentIdAndIsDeletedFalseOrderBySessionOrderAsc(classId, studentId).stream()
                .collect(Collectors.toMap(item -> item.getSessionOrder(), item -> item.getStatus().name(), (first, ignored) -> first));

        var lessons = lessonRepository.findByCourseIdAndIsDeletedFalseOrderBySessionOrderAsc(courseClass.getCourse().getId())
                .stream().map(lesson -> StudentClassResponse.Lesson.builder()
                        .id(lesson.getId()).sessionOrder(lesson.getSessionOrder()).title(lesson.getLessonTitle())
                        .targetSkills(lesson.getTargetSkills()).content(lesson.getLessonContent())
                        .materialsUrl(lesson.getMaterialsUrl()).audioMaterialsUrl(lesson.getAudioMaterialsUrl()).build())
                .toList();

        var sessions = sessionRepository.findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(classId).stream()
                .map(session -> {
                    var room = liveRoomRepository.findBySessionId(session.getId()).orElse(null);
                    List<RoomRecordingResponse> recordings = room == null
                            ? List.of() : liveRoomService.getRecordings(room.getId()).stream()
                                    .filter(recording -> "READY".equalsIgnoreCase(recording.getStatus())).toList();
                    return StudentClassResponse.Session.builder()
                            .session(scheduleMapper.toSessionResponse(session))
                            .roomOpen(room != null && Boolean.TRUE.equals(room.getIsOpen()) && !Boolean.TRUE.equals(room.getIsLocked()))
                            .attendanceStatus(attendanceBySession.get(session.getSessionNumber()))
                            .recordings(recordings).build();
                }).toList();

        return StudentClassResponse.builder().classId(classId).classCode(courseClass.getClassCode())
                .className(courseClass.getClassName()).courseName(courseClass.getCourse().getCourseName())
                .learningFormat(courseClass.getLearningFormat().name()).lessons(lessons).sessions(sessions).build();
    }
}
