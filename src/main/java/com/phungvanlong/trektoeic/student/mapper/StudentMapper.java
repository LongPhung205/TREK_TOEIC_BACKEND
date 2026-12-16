package com.phungvanlong.trektoeic.student.mapper;

import com.phungvanlong.trektoeic.student.dto.response.ClassTransferResponse;
import com.phungvanlong.trektoeic.student.dto.response.StudentSuspensionResponse;
import com.phungvanlong.trektoeic.student.entity.StudentClassTransfer;
import com.phungvanlong.trektoeic.student.entity.StudentSuspension;
import com.phungvanlong.trektoeic.student.dto.StudentClassResponse;
import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.live.dto.response.RoomRecordingResponse;
import com.phungvanlong.trektoeic.student.dto.response.SuggestedClassForResumeDto;
import com.phungvanlong.trektoeic.course.entity.CourseClass;

import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Mapper for Student academic requests (class transfers, suspensions).
 */
@Component
public class StudentMapper {

    public StudentClassResponse.Lesson toStudentLesson(CurriculumLesson lesson) {
        return StudentClassResponse.Lesson.builder().id(lesson.getId()).sessionOrder(lesson.getSessionOrder())
            .title(lesson.getLessonTitle()).targetSkills(lesson.getTargetSkills()).content(lesson.getLessonContent())
            .materialsUrl(lesson.getMaterialsUrl()).audioMaterialsUrl(lesson.getAudioMaterialsUrl()).build();
    }

    public StudentClassResponse.Session toStudentSession(ScheduledSessionResponse session, boolean roomOpen,
                                                         String attendanceStatus, List<RoomRecordingResponse> recordings) {
        return StudentClassResponse.Session.builder().session(session).roomOpen(roomOpen)
            .attendanceStatus(attendanceStatus).recordings(recordings).build();
    }

    public StudentClassResponse toStudentClassResponse(Long classId, String classCode, String className,
                                                       String courseName, String learningFormat, List<StudentClassResponse.Lesson> lessons,
                                                       List<StudentClassResponse.Session> sessions) {
        return StudentClassResponse.builder().classId(classId).classCode(classCode).className(className)
            .courseName(courseName).learningFormat(learningFormat).lessons(lessons).sessions(sessions).build();
    }

    public SuggestedClassForResumeDto toSuggestedClassForResume(CourseClass courseClass,
                                                                int completedSessions, int totalSessions, int matchDelta) {
        return SuggestedClassForResumeDto.builder().classId(courseClass.getId()).classCode(courseClass.getClassCode())
            .className(courseClass.getClassName()).currentStudents(courseClass.getCurrentStudents())
            .maxStudents(courseClass.getMaxStudents()).completedSessions(completedSessions)
            .totalSessions(totalSessions).startDate(courseClass.getStartDate()).endDate(courseClass.getEndDate())
            .scheduleText(courseClass.getScheduleText()).matchDelta(matchDelta).build();
    }

    public ClassTransferResponse toTransferResponse(StudentClassTransfer transfer) {
        if (transfer == null) {
            return null;
        }

        String studentName = null;
        String studentEmail = null;
        Long studentAccountId = null;
        if (transfer.getStudent() != null) {
            studentAccountId = transfer.getStudent().getId();
            studentEmail = transfer.getStudent().getEmail();
            studentName = transfer.getStudent().getUserProfile() != null
                ? transfer.getStudent().getUserProfile().getFullName()
                : transfer.getStudent().getEmail();
        }

        String approvedByName = null;
        Long approvedById = null;
        if (transfer.getApprovedBy() != null) {
            approvedById = transfer.getApprovedBy().getId();
            approvedByName = transfer.getApprovedBy().getUserProfile() != null
                ? transfer.getApprovedBy().getUserProfile().getFullName()
                : transfer.getApprovedBy().getEmail();
        }

        Long fromClassId = transfer.getFromClass() != null ? transfer.getFromClass().getId() : null;
        String fromClassCode = transfer.getFromClass() != null ? transfer.getFromClass().getClassCode() : null;
        String fromClassName = transfer.getFromClass() != null ? transfer.getFromClass().getClassName() : null;

        Long toClassId = transfer.getToClass() != null ? transfer.getToClass().getId() : null;
        String toClassCode = transfer.getToClass() != null ? transfer.getToClass().getClassCode() : null;
        String toClassName = transfer.getToClass() != null ? transfer.getToClass().getClassName() : null;

        return ClassTransferResponse.builder()
            .id(transfer.getId())
            .studentAccountId(studentAccountId)
            .studentName(studentName)
            .studentEmail(studentEmail)
            .fromClassId(fromClassId)
            .fromClassCode(fromClassCode)
            .fromClassName(fromClassName)
            .toClassId(toClassId)
            .toClassCode(toClassCode)
            .toClassName(toClassName)
            .requestReason(transfer.getRequestReason())
            .status(transfer.getStatus())
            .approvedById(approvedById)
            .approvedByName(approvedByName)
            .approvalNote(transfer.getApprovalNote())
            .createdAt(transfer.getCreatedAt())
            .build();
    }

    public StudentSuspensionResponse toSuspensionResponse(StudentSuspension suspension) {
        if (suspension == null) {
            return null;
        }

        String studentName = null;
        String studentEmail = null;
        Long studentAccountId = null;
        if (suspension.getStudent() != null) {
            studentAccountId = suspension.getStudent().getId();
            studentEmail = suspension.getStudent().getEmail();
            studentName = suspension.getStudent().getUserProfile() != null
                ? suspension.getStudent().getUserProfile().getFullName()
                : suspension.getStudent().getEmail();
        }

        Long classId = suspension.getCourseClass() != null ? suspension.getCourseClass().getId() : null;
        String classCode = suspension.getCourseClass() != null ? suspension.getCourseClass().getClassCode() : null;
        String className = suspension.getCourseClass() != null ? suspension.getCourseClass().getClassName() : null;
        String courseName = (suspension.getCourseClass() != null && suspension.getCourseClass().getCourse() != null)
            ? suspension.getCourseClass().getCourse().getCourseName()
            : null;

        int totalSessions = (suspension.getCourseClass() != null
            && suspension.getCourseClass().getCourse() != null
            && suspension.getCourseClass().getCourse().getTotalSessions() != null)
            ? suspension.getCourseClass().getCourse().getTotalSessions()
            : 24;

        Long resumedClassId = suspension.getResumedClass() != null ? suspension.getResumedClass().getId() : null;
        String resumedClassCode = suspension.getResumedClass() != null ? suspension.getResumedClass().getClassCode() : null;
        String resumedClassName = suspension.getResumedClass() != null ? suspension.getResumedClass().getClassName() : null;

        return StudentSuspensionResponse.builder()
            .id(suspension.getId())
            .studentAccountId(studentAccountId)
            .studentName(studentName)
            .studentEmail(studentEmail)
            .classId(classId)
            .classCode(classCode)
            .className(className)
            .courseName(courseName)
            .completedSessionsCount(suspension.getCompletedSessionsCount())
            .totalSessions(totalSessions)
            .suspendedAt(suspension.getSuspendedAt())
            .expiredDate(suspension.getExpiredDate())
            .status(suspension.getStatus())
            .reason(suspension.getReason())
            .resumedClassId(resumedClassId)
            .resumedClassCode(resumedClassCode)
            .resumedClassName(resumedClassName)
            .build();
    }
}
