package com.phungvanlong.trektoeic.teacher.mapper;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkAssignmentResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkSubmissionResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.StudentEvaluationResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherClassSummaryResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherProfileSummaryResponse;
import com.phungvanlong.trektoeic.teacher.entity.HomeworkAssignment;
import com.phungvanlong.trektoeic.teacher.dto.request.HomeworkTestPartRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.HomeworkAttachmentRequest;
import com.phungvanlong.trektoeic.teacher.entity.StudentEvaluation;
import com.phungvanlong.trektoeic.teacher.entity.StudentHomeworkSubmission;
import org.springframework.stereotype.Component;

/**
 * Mapper for Teacher module entities (assignments, submissions, evaluations, profiles).
 */
@Component
public class TeacherMapper {

    public HomeworkAssignmentResponse toAssignmentResponse(HomeworkAssignment entity, long totalSubmissions) {
        if (entity == null) {
            return null;
        }

        String teacherName = entity.getTeacher() != null ? entity.getTeacher().getEmail() : "Giáo viên";
        String classCode = entity.getCourseClass() != null ? entity.getCourseClass().getClassCode() : "";

        Long classId = entity.getCourseClass() != null ? entity.getCourseClass().getId() : null;
        Long teacherId = entity.getTeacher() != null ? entity.getTeacher().getId() : null;
        Long curriculumId = entity.getCurriculumLesson() != null ? entity.getCurriculumLesson().getId() : null;

        return HomeworkAssignmentResponse.builder()
            .id(entity.getId())
            .classId(classId)
            .classCode(classCode)
            .teacherId(teacherId)
            .teacherName(teacherName)
            .curriculumId(curriculumId)
            .sessionOrder(entity.getSessionOrder())
            .title(entity.getTitle())
            .assignmentType(entity.getAssignmentType())
            .assignmentTypeDescription(entity.getAssignmentType() != null ? entity.getAssignmentType().getDescription() : "")
            .testId(entity.getTestId())
            .testParts(entity.getTestParts() == null ? java.util.List.of() : entity.getTestParts().stream()
                .map(part -> new HomeworkTestPartRequest(part.getTest().getId(), part.getPartNumber()))
                .toList())
            .questionIds(entity.getQuestionIds() == null ? java.util.List.of() : entity.getQuestionIds())
            .attachments(entity.getAttachments() == null ? java.util.List.of() : entity.getAttachments().stream()
                .map(file -> new HomeworkAttachmentRequest(file.getName(), file.getUrl(), file.getType()))
                .toList())
            .dueDate(entity.getDueDate())
            .allowLateSubmission(entity.getAllowLateSubmission())
            .maxScore(entity.getMaxScore())
            .instructions(entity.getInstructions())
            .status(entity.getStatus())
            .statusDescription(entity.getStatus() != null ? entity.getStatus().getDescription() : "")
            .totalSubmissions(totalSubmissions)
            .createdAt(entity.getCreatedAt())
            .build();
    }

    public HomeworkSubmissionResponse toSubmissionResponse(StudentHomeworkSubmission entity) {
        if (entity == null) {
            return null;
        }

        String studentName = entity.getStudent() != null ? entity.getStudent().getEmail() : "";
        String studentEmail = entity.getStudent() != null ? entity.getStudent().getEmail() : "";
        String gradedByName = entity.getGradedBy() != null ? entity.getGradedBy().getEmail() : null;

        Long assignmentId = entity.getAssignment() != null ? entity.getAssignment().getId() : null;
        String assignmentTitle = entity.getAssignment() != null ? entity.getAssignment().getTitle() : null;
        Long studentId = entity.getStudent() != null ? entity.getStudent().getId() : null;
        Long gradedById = entity.getGradedBy() != null ? entity.getGradedBy().getId() : null;

        return HomeworkSubmissionResponse.builder()
            .id(entity.getId())
            .assignmentId(assignmentId)
            .assignmentTitle(assignmentTitle)
            .studentId(studentId)
            .studentName(studentName)
            .studentEmail(studentEmail)
            .submissionTime(entity.getSubmissionTime())
            .score(entity.getScore())
            .isLate(entity.getIsLate())
            .submissionData(entity.getSubmissionData())
            .teacherFeedback(entity.getTeacherFeedback())
            .gradedById(gradedById)
            .gradedByName(gradedByName)
            .gradedAt(entity.getGradedAt())
            .status(entity.getStatus())
            .statusDescription(entity.getStatus() != null ? entity.getStatus().getDescription() : "")
            .build();
    }

    public StudentEvaluationResponse toEvaluationResponse(StudentEvaluation entity) {
        if (entity == null) {
            return null;
        }

        String studentName = entity.getStudent() != null ? entity.getStudent().getEmail() : "";
        String teacherName = entity.getTeacher() != null ? entity.getTeacher().getEmail() : "";

        Long classId = entity.getCourseClass() != null ? entity.getCourseClass().getId() : null;
        Long studentId = entity.getStudent() != null ? entity.getStudent().getId() : null;
        Long teacherId = entity.getTeacher() != null ? entity.getTeacher().getId() : null;

        return StudentEvaluationResponse.builder()
            .id(entity.getId())
            .classId(classId)
            .studentId(studentId)
            .studentName(studentName)
            .teacherId(teacherId)
            .teacherName(teacherName)
            .evaluationPeriod(entity.getEvaluationPeriod())
            .evaluationPeriodDescription(entity.getEvaluationPeriod() != null ? entity.getEvaluationPeriod().getDescription() : "")
            .listeningAssessment(entity.getListeningAssessment())
            .readingAssessment(entity.getReadingAssessment())
            .attitudeAssessment(entity.getAttitudeAssessment())
            .recommendedAction(entity.getRecommendedAction())
            .evaluatedAt(entity.getEvaluatedAt())
            .build();
    }

    public TeacherProfileSummaryResponse toTeacherProfileSummary(Account account, TeacherProfile tp) {
        if (account == null) {
            return null;
        }

        UserProfile up = account.getUserProfile();

        return TeacherProfileSummaryResponse.builder()
            .accountId(account.getId())
            .email(account.getEmail())
            .fullName(up != null ? up.getFullName() : account.getEmail())
            .avatarUrl(up != null ? up.getAvatarUrl() : null)
            .phoneNumber(account.getPhoneNumber())
            .teacherCode(tp != null ? tp.getTeacherCode() : null)
            .specialization(tp != null ? tp.getSpecialization() : null)
            .toeicScore(tp != null ? tp.getToeicScore() : null)
            .experienceYears(tp != null ? tp.getExperienceYears() : null)
            .certificateDetails(tp != null ? tp.getCertificateDetails() : null)
            .build();
    }

    public TeacherClassSummaryResponse toTeacherClassSummary(CourseClass c, int completedSessions) {
        if (c == null) {
            return null;
        }

        int max = c.getMaxStudents() != null ? c.getMaxStudents() : 0;
        int current = c.getCurrentStudents() != null ? c.getCurrentStudents() : 0;
        double capacityRate = max > 0 ? Math.round((current * 100.0 / max) * 10.0) / 10.0 : 0.0;

        int totalSessions = (c.getCourse() != null && c.getCourse().getTotalSessions() != null)
            ? c.getCourse().getTotalSessions()
            : 24;

        double progress = totalSessions > 0 ? Math.round((completedSessions * 100.0 / totalSessions) * 10.0) / 10.0 : 0.0;

        String courseTitle = c.getCourse() != null ? c.getCourse().getCourseName() : null;
        Integer targetScore = c.getCourse() != null ? c.getCourse().getTargetScore() : null;

        String bannerUrl = (c.getBannerUrl() != null && !c.getBannerUrl().isBlank())
            ? c.getBannerUrl()
            : (c.getCourse() != null ? c.getCourse().getBannerUrl() : null);

        return TeacherClassSummaryResponse.builder()
            .classId(c.getId())
            .classCode(c.getClassCode())
            .className(c.getClassName())
            .courseTitle(courseTitle)
            .targetScore(targetScore)
            .learningFormat(c.getLearningFormat())
            .classroomName(c.getRoomOrLink())
            .roomOrLink(c.getRoomOrLink())
            .bannerUrl(bannerUrl)
            .currentStudents(current)
            .maxStudents(max)
            .capacityRatePercent(capacityRate)
            .completedSessions(completedSessions)
            .totalSessions(totalSessions)
            .progressPercent(progress)
            .startDate(c.getStartDate())
            .endDate(c.getEndDate())
            .status(c.getStatus())
            .scheduleText(c.getScheduleText())
            .build();
    }
}
