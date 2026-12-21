package com.phungvanlong.trektoeic.teacher.mapper;

import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkAssignmentResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkSubmissionResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.StudentEvaluationResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherClassSummaryResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherProfileSummaryResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.teacher.dto.request.HomeworkAttachmentRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.HomeworkTestPartRequest;
import com.phungvanlong.trektoeic.teacher.entity.HomeworkAssignment;
import com.phungvanlong.trektoeic.teacher.entity.StudentEvaluation;
import com.phungvanlong.trektoeic.teacher.entity.StudentHomeworkSubmission;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TeacherMapper {

    @Mapping(target = "classId", source = "entity.courseClass.id")
    @Mapping(target = "classCode", source = "entity.courseClass.classCode")
    @Mapping(target = "teacherId", source = "entity.teacher.id")
    @Mapping(target = "teacherName", expression = "java(entity.getTeacher() != null ? entity.getTeacher().getEmail() : \"Giáo viên\")")
    @Mapping(target = "curriculumId", source = "entity.curriculumLesson.id")
    @Mapping(target = "assignmentTypeDescription", expression = "java(entity.getAssignmentType() != null ? entity.getAssignmentType().getDescription() : \"\")")
    @Mapping(target = "testParts", expression = "java(toTestParts(entity))")
    @Mapping(target = "questionIds", expression = "java(entity.getQuestionIds() == null ? java.util.List.of() : entity.getQuestionIds())")
    @Mapping(target = "attachments", expression = "java(toAttachments(entity))")
    @Mapping(target = "statusDescription", expression = "java(entity.getStatus() != null ? entity.getStatus().getDescription() : \"\")")
    @Mapping(target = "totalSubmissions", source = "totalSubmissions")
    HomeworkAssignmentResponse toAssignmentResponse(HomeworkAssignment entity, long totalSubmissions);

    @Mapping(target = "assignmentId", source = "assignment.id")
    @Mapping(target = "assignmentTitle", source = "assignment.title")
    @Mapping(target = "studentId", source = "student.id")
    @Mapping(target = "studentName", source = "student.email")
    @Mapping(target = "studentEmail", source = "student.email")
    @Mapping(target = "gradedById", source = "gradedBy.id")
    @Mapping(target = "gradedByName", source = "gradedBy.email")
    @Mapping(target = "statusDescription", expression = "java(entity.getStatus() != null ? entity.getStatus().getDescription() : \"\")")
    HomeworkSubmissionResponse toSubmissionResponse(StudentHomeworkSubmission entity);

    @Mapping(target = "classId", source = "courseClass.id")
    @Mapping(target = "studentId", source = "student.id")
    @Mapping(target = "studentName", source = "student.email")
    @Mapping(target = "teacherId", source = "teacher.id")
    @Mapping(target = "teacherName", source = "teacher.email")
    @Mapping(target = "evaluationPeriodDescription", expression = "java(entity.getEvaluationPeriod() != null ? entity.getEvaluationPeriod().getDescription() : \"\")")
    StudentEvaluationResponse toEvaluationResponse(StudentEvaluation entity);

    @Mapping(target = "accountId", source = "account.id")
    @Mapping(target = "email", source = "account.email")
    @Mapping(target = "fullName", expression = "java(account.getUserProfile() != null && account.getUserProfile().getFullName() != null ? account.getUserProfile().getFullName() : account.getEmail())")
    @Mapping(target = "avatarUrl", source = "account.userProfile.avatarUrl")
    @Mapping(target = "teacherCode", source = "tp.teacherCode")
    @Mapping(target = "specialization", source = "tp.specialization")
    @Mapping(target = "toeicScore", source = "tp.toeicScore")
    @Mapping(target = "experienceYears", source = "tp.experienceYears")
    @Mapping(target = "certificateDetails", source = "tp.certificateDetails")
    TeacherProfileSummaryResponse toTeacherProfileSummary(Account account, TeacherProfile tp);

    @Mapping(target = "classId", source = "c.id")
    @Mapping(target = "courseTitle", source = "c.course.courseName")
    @Mapping(target = "targetScore", source = "c.course.targetScore")
    @Mapping(target = "classroomName", source = "c.roomOrLink")
    @Mapping(target = "roomOrLink", source = "c.roomOrLink")
    @Mapping(target = "bannerUrl", expression = "java(resolveBanner(c))")
    @Mapping(target = "currentStudents", expression = "java(safeInt(c.getCurrentStudents()))")
    @Mapping(target = "maxStudents", expression = "java(safeInt(c.getMaxStudents()))")
    @Mapping(target = "capacityRatePercent", expression = "java(capacityRate(c))")
    @Mapping(target = "completedSessions", source = "completedSessions")
    @Mapping(target = "totalSessions", expression = "java(totalSessions(c))")
    @Mapping(target = "progressPercent", expression = "java(progressPercent(c, completedSessions))")
    TeacherClassSummaryResponse toTeacherClassSummary(CourseClass c, int completedSessions);

    default List<HomeworkTestPartRequest> toTestParts(HomeworkAssignment entity) {
        if (entity.getTestParts() == null) return List.of();
        return entity.getTestParts().stream()
                .map(part -> new HomeworkTestPartRequest(part.getTest().getId(), part.getPartNumber())).toList();
    }

    default List<HomeworkAttachmentRequest> toAttachments(HomeworkAssignment entity) {
        if (entity.getAttachments() == null) return List.of();
        return entity.getAttachments().stream()
                .map(file -> new HomeworkAttachmentRequest(file.getName(), file.getUrl(), file.getType())).toList();
    }

    default int safeInt(Integer value) { return value == null ? 0 : value; }
    default int totalSessions(CourseClass courseClass) {
        Integer total = courseClass.getCourse() != null ? courseClass.getCourse().getTotalSessions() : null;
        return total != null ? total : 24;
    }
    default double capacityRate(CourseClass courseClass) {
        int max = safeInt(courseClass.getMaxStudents());
        return max > 0 ? Math.round((safeInt(courseClass.getCurrentStudents()) * 1000.0) / max) / 10.0 : 0.0;
    }
    default double progressPercent(CourseClass courseClass, int completedSessions) {
        int total = totalSessions(courseClass);
        return total > 0 ? Math.round((completedSessions * 1000.0) / total) / 10.0 : 0.0;
    }
    default String resolveBanner(CourseClass courseClass) {
        return courseClass.getBannerUrl() != null && !courseClass.getBannerUrl().isBlank()
                ? courseClass.getBannerUrl()
                : courseClass.getCourse() != null ? courseClass.getCourse().getBannerUrl() : null;
    }
}
