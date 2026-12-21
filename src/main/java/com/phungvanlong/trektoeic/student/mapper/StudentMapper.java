package com.phungvanlong.trektoeic.student.mapper;

import com.phungvanlong.trektoeic.live.dto.response.RoomRecordingResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import com.phungvanlong.trektoeic.student.dto.StudentClassResponse;
import com.phungvanlong.trektoeic.student.dto.response.ClassTransferResponse;
import com.phungvanlong.trektoeic.student.dto.response.StudentSuspensionResponse;
import com.phungvanlong.trektoeic.student.dto.response.SuggestedClassForResumeDto;
import com.phungvanlong.trektoeic.student.entity.StudentClassTransfer;
import com.phungvanlong.trektoeic.student.entity.StudentSuspension;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface StudentMapper {

    @Mapping(target = "title", source = "lessonTitle")
    @Mapping(target = "content", source = "lessonContent")
    StudentClassResponse.Lesson toStudentLesson(CurriculumLesson lesson);

    StudentClassResponse.Session toStudentSession(ScheduledSessionResponse session, boolean roomOpen,
                                                  String attendanceStatus, List<RoomRecordingResponse> recordings);

    StudentClassResponse toStudentClassResponse(Long classId, String classCode, String className,
                                                String courseName, String learningFormat,
                                                List<StudentClassResponse.Lesson> lessons,
                                                List<StudentClassResponse.Session> sessions);

    @Mapping(target = "classId", source = "courseClass.id")
    @Mapping(target = "classCode", source = "courseClass.classCode")
    @Mapping(target = "className", source = "courseClass.className")
    @Mapping(target = "currentStudents", source = "courseClass.currentStudents")
    @Mapping(target = "maxStudents", source = "courseClass.maxStudents")
    @Mapping(target = "startDate", source = "courseClass.startDate")
    @Mapping(target = "endDate", source = "courseClass.endDate")
    @Mapping(target = "scheduleText", source = "courseClass.scheduleText")
    @Mapping(target = "completedSessions", source = "completedSessions")
    @Mapping(target = "totalSessions", source = "totalSessions")
    SuggestedClassForResumeDto toSuggestedClassForResume(CourseClass courseClass,
                                                         int completedSessions, int totalSessions, int matchDelta);

    @Mapping(target = "studentAccountId", source = "student.id")
    @Mapping(target = "studentEmail", source = "student.email")
    @Mapping(target = "studentName", expression = "java(displayName(transfer.getStudent()))")
    @Mapping(target = "fromClassId", source = "fromClass.id")
    @Mapping(target = "fromClassCode", source = "fromClass.classCode")
    @Mapping(target = "fromClassName", source = "fromClass.className")
    @Mapping(target = "toClassId", source = "toClass.id")
    @Mapping(target = "toClassCode", source = "toClass.classCode")
    @Mapping(target = "toClassName", source = "toClass.className")
    @Mapping(target = "approvedById", source = "approvedBy.id")
    @Mapping(target = "approvedByName", expression = "java(displayName(transfer.getApprovedBy()))")
    ClassTransferResponse toTransferResponse(StudentClassTransfer transfer);

    @Mapping(target = "studentAccountId", source = "student.id")
    @Mapping(target = "studentEmail", source = "student.email")
    @Mapping(target = "studentName", expression = "java(displayName(suspension.getStudent()))")
    @Mapping(target = "classId", source = "courseClass.id")
    @Mapping(target = "classCode", source = "courseClass.classCode")
    @Mapping(target = "className", source = "courseClass.className")
    @Mapping(target = "courseName", source = "courseClass.course.courseName")
    @Mapping(target = "totalSessions", expression = "java(resolveTotalSessions(suspension))")
    @Mapping(target = "resumedClassId", source = "resumedClass.id")
    @Mapping(target = "resumedClassCode", source = "resumedClass.classCode")
    @Mapping(target = "resumedClassName", source = "resumedClass.className")
    StudentSuspensionResponse toSuspensionResponse(StudentSuspension suspension);

    default String displayName(Account account) {
        if (account == null) return null;
        return account.getUserProfile() != null
                ? account.getUserProfile().getFullName() : account.getEmail();
    }

    default int resolveTotalSessions(StudentSuspension suspension) {
        Integer total = suspension.getCourseClass() != null && suspension.getCourseClass().getCourse() != null
                ? suspension.getCourseClass().getCourse().getTotalSessions() : null;
        return total != null ? total : 24;
    }
}
