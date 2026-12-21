package com.phungvanlong.trektoeic.teacher.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkAssignmentResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.HomeworkSubmissionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.teacher.dto.request.CreateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.GradeSubmissionRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.SubmitHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.dto.request.UpdateHomeworkRequest;
import com.phungvanlong.trektoeic.teacher.service.HomeworkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/teacher/homework", "/teacher/homework", "/api/teacher/homework"})
@RequiredArgsConstructor
@Tag(name = "Homework & Grading Management", description = "Các API Quản lý giao bài tập về nhà, tự động chấm điểm và chấm nghe chép chính tả (KH05)")
public class TeacherHomeworkController {

    private final HomeworkService homeworkService;

    @GetMapping({"/classes/{classId}", "/api/v1/teacher/classes/{classId}/homework", "/teacher/classes/{classId}/homework"})
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'STUDENT')")
    @Operation(summary = "Lấy danh sách các bài tập về nhà đã giao theo lớp học")
    public ResponseEntity<ApiResponse<List<HomeworkAssignmentResponse>>> getHomeworkByClass(@PathVariable Long classId) {
        List<HomeworkAssignmentResponse> assignments = homeworkService.getHomeworkByClass(classId);
        return ResponseEntity.ok(ApiResponse.success(assignments));
    }

    @GetMapping("/{assignmentId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'STUDENT')")
    @Operation(summary = "Lấy thông tin chi tiết bài tập theo ID")
    public ResponseEntity<ApiResponse<HomeworkAssignmentResponse>> getHomeworkById(@PathVariable Long assignmentId) {
        HomeworkAssignmentResponse assignment = homeworkService.getHomeworkById(assignmentId);
        return ResponseEntity.ok(ApiResponse.success(assignment));
    }

    @GetMapping("/{assignmentId}/attachments/{attachmentIndex}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Tải đáp án riêng tư của bài tập")
    public ResponseEntity<Void> downloadHomeworkAttachment(
        @PathVariable Long assignmentId,
        @PathVariable Integer attachmentIndex
    ) {
        String downloadUrl = homeworkService.createAttachmentDownloadUrl(assignmentId, attachmentIndex);
        return ResponseEntity.status(HttpStatus.FOUND)
            .header(HttpHeaders.LOCATION, downloadUrl)
            .build();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Tạo mới bài tập về nhà cho lớp học (KH-M02)")
    public ResponseEntity<ApiResponse<HomeworkAssignmentResponse>> createHomework(
        @Valid @RequestBody CreateHomeworkRequest request
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        HomeworkAssignmentResponse created = homeworkService.createHomework(teacherId, request);
        return ResponseEntity.ok(ApiResponse.success("Giao bài tập mới thành công", created));
    }

    @PutMapping("/{assignmentId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Cập nhật bài tập về nhà")
    public ResponseEntity<ApiResponse<HomeworkAssignmentResponse>> updateHomework(
        @PathVariable Long assignmentId,
        @Valid @RequestBody UpdateHomeworkRequest request
    ) {
        HomeworkAssignmentResponse updated = homeworkService.updateHomework(assignmentId, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật bài tập thành công", updated));
    }

    @DeleteMapping("/{assignmentId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Xóa bài tập về nhà")
    public ResponseEntity<ApiResponse<Void>> deleteHomework(@PathVariable Long assignmentId) {
        homeworkService.deleteHomework(assignmentId);
        return ResponseEntity.ok(ApiResponse.success("Xóa bài tập thành công", null));
    }

    @GetMapping("/{assignmentId}/submissions")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Lấy danh sách các bài làm đã nộp của học viên")
    public ResponseEntity<ApiResponse<List<HomeworkSubmissionResponse>>> getSubmissions(@PathVariable Long assignmentId) {
        List<HomeworkSubmissionResponse> submissions = homeworkService.getSubmissionsByAssignment(assignmentId);
        return ResponseEntity.ok(ApiResponse.success(submissions));
    }

    @PostMapping("/{assignmentId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Học viên nộp bài làm trắc nghiệm hoặc bài nghe chép chính tả")
    public ResponseEntity<ApiResponse<HomeworkSubmissionResponse>> submitHomework(
        @PathVariable Long assignmentId,
        @Valid @RequestBody SubmitHomeworkRequest request
    ) {
        Long studentId = SecurityUtils.getCurrentUserId();
        HomeworkSubmissionResponse submission = homeworkService.submitHomework(studentId, assignmentId, request);
        return ResponseEntity.ok(ApiResponse.success("Nộp bài tập thành công", submission));
    }

    @PostMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Giáo viên chấm điểm và nhập lời phê nhận xét bài làm học viên")
    public ResponseEntity<ApiResponse<HomeworkSubmissionResponse>> gradeSubmission(
        @PathVariable Long submissionId,
        @Valid @RequestBody GradeSubmissionRequest request
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        HomeworkSubmissionResponse graded = homeworkService.gradeSubmission(teacherId, submissionId, request);
        return ResponseEntity.ok(ApiResponse.success("Chấm điểm và trả bài thành công", graded));
    }

    @PostMapping("/{assignmentId}/remind")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Gửi thông báo nhắc nhở nộp bài tập đến các học viên chưa nộp")
    public ResponseEntity<ApiResponse<Void>> remindHomework(@PathVariable Long assignmentId) {
        homeworkService.remindHomework(assignmentId);
        return ResponseEntity.ok(ApiResponse.success("Đã gửi thông báo nhắc nhở nộp bài tập", null));
    }
}
