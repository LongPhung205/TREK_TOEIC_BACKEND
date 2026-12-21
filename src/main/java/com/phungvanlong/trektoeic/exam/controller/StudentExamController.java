package com.phungvanlong.trektoeic.exam.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptProgressResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptResultResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptReviewResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.exam.dto.response.MyAttemptItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.PartStatDto;
import com.phungvanlong.trektoeic.exam.dto.response.StudentExamTestItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.StudentResultsSummaryResponse;
import com.phungvanlong.trektoeic.question.dto.response.TestSeriesResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.exam.dto.request.SaveProgressRequest;
import com.phungvanlong.trektoeic.exam.dto.request.StartPracticeRequest;
import com.phungvanlong.trektoeic.exam.dto.request.StartTestRequest;
import com.phungvanlong.trektoeic.exam.dto.request.SubmitAttemptRequest;
import com.phungvanlong.trektoeic.exam.service.StudentExamService;
import com.phungvanlong.trektoeic.question.service.TestSeriesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

/**
 * Controller cho Phân hệ Thi trực tuyến & Luyện đề TOEIC (FC_thitructuyen).
 * Phục vụ học viên tham gia thi thử, luyện tập, auto-save tiến độ và xem kết quả.
 */
@RestController
@RequestMapping({"/exam", "/api/v1/exam", "/api/exam"})
@RequiredArgsConstructor
@Tag(name = "Online Exam Taking", description = "Các API Phân hệ Thi trực tuyến & Luyện đề TOEIC (FC_thitructuyen)")
public class StudentExamController {

    private final StudentExamService studentExamService;
    private final TestSeriesService testSeriesService;

    // ==========================================
    // 1. TT01: DANH SÁCH ĐỀ THI VÀ BỘ ĐỀ
    // ==========================================

    @GetMapping("/series")
    @Operation(summary = "TT01: Lấy danh sách bộ đề thi TOEIC đã xuất bản cho học viên")
    public ResponseEntity<ApiResponse<List<TestSeriesResponse>>> getAllSeries() {
        return ResponseEntity.ok(ApiResponse.success(testSeriesService.getAllSeries()));
    }

    @GetMapping("/tests")
    @Operation(summary = "TT01: Lấy danh sách đề thi đã xuất bản cho học viên")
    public ResponseEntity<ApiResponse<PageResponse<StudentExamTestItemResponse>>> getAvailableTests(
            @RequestParam(required = false) String series,
            @RequestParam(defaultValue = "ALL") String statusFilter,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<StudentExamTestItemResponse> response = studentExamService.getAvailableTests(series, statusFilter, keyword, pageable);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(response)));
    }

    @GetMapping("/tests/{testId}")
    @Operation(summary = "TT01 / TT02: Lấy thông tin tổng quan của một đề thi")
    public ResponseEntity<ApiResponse<StudentExamTestItemResponse>> getTestOverview(@PathVariable Long testId) {
        StudentExamTestItemResponse response = studentExamService.getTestOverview(testId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ==========================================
    // 2. TT02 & TT03: KHỞI TẠO & LÀM BÀI THI
    // ==========================================

    @PostMapping("/tests/{testId}/start")
    @Operation(summary = "TT02 -> TT03: Bắt đầu hoặc tiếp tục một lượt thi (Full Test hoặc Luyện theo Part)")
    public ResponseEntity<ApiResponse<AttemptStartResponse>> startExamAttempt(
            @PathVariable Long testId,
            @RequestBody(required = false) StartTestRequest request
    ) {
        AttemptStartResponse response = studentExamService.startExamAttempt(testId, request);
        return ResponseEntity.ok(ApiResponse.success("Khởi tạo lượt thi thành công", response));
    }

    @PostMapping("/practice/start")
    @Operation(summary = "TT04 -> TT03: Bắt đầu chế độ 'Luyện lại câu sai'")
    public ResponseEntity<ApiResponse<AttemptStartResponse>> startPracticeAttempt(
            @Valid @RequestBody StartPracticeRequest request
    ) {
        AttemptStartResponse response = studentExamService.startPracticeAttempt(request);
        return ResponseEntity.ok(ApiResponse.success("Bắt đầu luyện tập thành công", response));
    }

    @GetMapping("/attempts/{attemptId}/resume")
    @Operation(summary = "TT03: Khôi phục tiến độ làm bài khi F5 hoặc mất kết nối")
    public ResponseEntity<ApiResponse<AttemptProgressResponse>> resumeAttempt(@PathVariable Long attemptId) {
        AttemptProgressResponse response = studentExamService.resumeAttempt(attemptId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/attempts/{attemptId}/autosave")
    @Operation(summary = "TT03: Auto-save đáp án tạm vào Redis")
    public ResponseEntity<ApiResponse<Void>> saveProgress(
            @PathVariable Long attemptId,
            @RequestBody SaveProgressRequest request
    ) {
        studentExamService.saveProgress(attemptId, request);
        return ResponseEntity.ok(ApiResponse.success("Lưu tiến độ thành công", null));
    }

    // ==========================================
    // 3. TT03 -> TT04: NỘP BÀI & XEM BẢNG ĐIỂM
    // ==========================================

    @PostMapping("/attempts/{attemptId}/submit")
    @Operation(summary = "TT03 -> TT04: Nộp bài thi và chấm điểm tự động")
    public ResponseEntity<ApiResponse<AttemptResultResponse>> submitAttempt(
            @PathVariable Long attemptId,
            @RequestBody(required = false) SubmitAttemptRequest request
    ) {
        AttemptResultResponse response = studentExamService.submitAttempt(attemptId, request);
        return ResponseEntity.ok(ApiResponse.success("Nộp bài thi thành công", response));
    }

    @GetMapping("/attempts/{attemptId}/result")
    @Operation(summary = "TT04: Lấy bảng điểm và thống kê đúng/sai theo Part")
    public ResponseEntity<ApiResponse<AttemptResultResponse>> getAttemptResult(@PathVariable Long attemptId) {
        AttemptResultResponse response = studentExamService.getAttemptResult(attemptId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/attempts/{attemptId}/diagnostic")
    @Operation(summary = "TT04: Phân tích số câu sai theo Part và dạng câu")
    public ResponseEntity<ApiResponse<AttemptDiagnosticResponse>> getAttemptDiagnostic(
            @PathVariable Long attemptId) {
        AttemptDiagnosticResponse response = studentExamService.getAttemptDiagnostic(attemptId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ==========================================
    // 4. TT05: XEM LẠI LỜI GIẢI CHI TIẾT
    // ==========================================

    @GetMapping("/attempts/{attemptId}/review")
    @Operation(summary = "TT05: Xem lại chi tiết từng câu, đáp án đúng và giải thích ngữ pháp")
    public ResponseEntity<ApiResponse<AttemptReviewResponse>> getAttemptReview(@PathVariable Long attemptId) {
        AttemptReviewResponse response = studentExamService.getAttemptReview(attemptId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ==========================================
    // 5. LỊCH SỬ THI CỦA HỌC VIÊN
    // ==========================================

    @GetMapping("/my-attempts")
    @Operation(summary = "Lấy lịch sử các lượt thi đã nộp của học viên hiện tại")
    public ResponseEntity<ApiResponse<PageResponse<MyAttemptItemResponse>>> getMyAttempts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String keyword
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(50, size)), Sort.by(Sort.Direction.DESC, "submittedAt"));
        Page<MyAttemptItemResponse> response = studentExamService.getMyAttempts(pageable, category, fromDate, toDate, keyword);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(response)));
    }

    @GetMapping("/my-attempts/summary")
    @Operation(summary = "Get the current student's TOEIC result history summary")
    public ResponseEntity<ApiResponse<StudentResultsSummaryResponse>> getMyResultsSummary() {
        return ResponseEntity.ok(ApiResponse.success(studentExamService.getMyResultsSummary()));
    }

    @GetMapping("/my-attempts/part-stats-average")
    @Operation(summary = "Get the current student's weighted average accuracy across completed attempts by TOEIC part")
    public ResponseEntity<ApiResponse<List<PartStatDto>>> getMyAllAttemptPartStats() {
        return ResponseEntity.ok(ApiResponse.success(studentExamService.getMyAllAttemptPartStats()));
    }
}
