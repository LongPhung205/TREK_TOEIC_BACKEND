package com.phungvanlong.trektoeic.teacher.service;

import com.phungvanlong.trektoeic.teacher.dto.request.CreateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.GradeSubmissionRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.SubmitHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.UpdateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkAssignmentResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkSubmissionResponse;

import java.util.List;

public interface HomeworkService {

    List<HomeworkAssignmentResponse> getHomeworkByClass(Long classId);

    HomeworkAssignmentResponse getHomeworkById(Long assignmentId);

    String createAttachmentDownloadUrl(Long assignmentId, Integer attachmentIndex);

    HomeworkAssignmentResponse createHomework(Long teacherId, CreateHomeworkRequest request);

    HomeworkAssignmentResponse updateHomework(Long assignmentId, UpdateHomeworkRequest request);

    void deleteHomework(Long assignmentId);

    List<HomeworkSubmissionResponse> getSubmissionsByAssignment(Long assignmentId);

    HomeworkSubmissionResponse submitHomework(Long studentId, Long assignmentId, SubmitHomeworkRequest request);

    HomeworkSubmissionResponse gradeSubmission(Long teacherId, Long submissionId, GradeSubmissionRequest request);

    void remindHomework(Long assignmentId);
}
