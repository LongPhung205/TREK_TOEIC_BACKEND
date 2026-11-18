package com.phungvanlong.trektoeic.question.controller;

import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.question.dto.request.AddTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateGroupedQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreatePassageWithQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateRandomTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateTestSeriesRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.PassageFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.RandomTestGenerateRequest;
import com.phungvanlong.trektoeic.question.dto.request.RejectTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.ReorderTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.ToeicTestFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateTestSeriesRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.response.MediaUploadResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionImportBatchResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import com.phungvanlong.trektoeic.question.dto.response.TestSeriesResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import com.phungvanlong.trektoeic.question.service.QuestionImportService;
import com.phungvanlong.trektoeic.question.service.QuestionPassageService;
import com.phungvanlong.trektoeic.question.service.QuestionSeedService;
import com.phungvanlong.trektoeic.question.service.QuestionService;
import com.phungvanlong.trektoeic.question.service.TestSeriesService;
import com.phungvanlong.trektoeic.question.service.ToeicTestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/admin/questions", "/api/v1/admin/questions", "/api/admin/questions"})
@RequiredArgsConstructor
@Tag(name = "Question & Test Management", description = "Các API Quản lý ngân hàng câu hỏi, bài đọc passage, đề thi TOEIC và import hàng loạt (FC_quanlyde)")
public class AdminQuestionController {

    private final QuestionPassageService passageService;
    private final QuestionService questionService;
    private final ToeicTestService testService;
    private final QuestionSeedService seedService;
    private final QuestionImportService importService;
    private final FileStorageService fileStorageService;
    private final TestSeriesService seriesService;

    // ==========================================
    // 1. Passage APIs
    // ==========================================

    @PostMapping("/passages")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Tạo mới bài đọc / đoạn hội thoại chùm (Part 3, 4, 6, 7)")
    public ResponseEntity<ApiResponse<QuestionPassageResponse>> createPassage(
            @Valid @RequestBody CreatePassageRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        QuestionPassageResponse res = passageService.createPassage(request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    @PutMapping("/passages/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Cập nhật bài đọc / đoạn hội thoại")
    public ResponseEntity<ApiResponse<QuestionPassageResponse>> updatePassage(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePassageRequest request) {
        return ResponseEntity.ok(ApiResponse.success(passageService.updatePassage(id, request)));
    }

    @GetMapping("/passages/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy chi tiết passage theo ID")
    public ResponseEntity<ApiResponse<QuestionPassageResponse>> getPassageById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(passageService.getPassageById(id)));
    }

    @GetMapping("/passages/{id}/detail")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy chi tiết passage kèm danh sách câu hỏi trong chùm")
    public ResponseEntity<ApiResponse<QuestionPassageDetailResponse>> getPassageDetail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(passageService.getPassageDetail(id)));
    }

    @GetMapping("/passages")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Tìm kiếm / lọc danh sách bài đọc passage")
    public ResponseEntity<ApiResponse<PageResponse<QuestionPassageResponse>>> filterPassages(
            @ModelAttribute PassageFilterRequest filter,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(passageService.filterPassages(filter, pageable))));
    }

    @GetMapping("/passages/part/{partNumber}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy danh sách passage theo Part (3, 4, 6, 7)")
    public ResponseEntity<ApiResponse<List<QuestionPassageResponse>>> getPassagesByPart(@PathVariable Short partNumber) {
        return ResponseEntity.ok(ApiResponse.success(passageService.getPassagesByPart(partNumber)));
    }

    @DeleteMapping("/passages/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Xóa mềm passage (và toàn bộ câu hỏi thuộc passage)")
    public ResponseEntity<ApiResponse<Void>> deletePassage(@PathVariable Long id) {
        passageService.deletePassage(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // ==========================================
    // 2. Question APIs
    // ==========================================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Thêm mới câu hỏi đơn lẻ")
    public ResponseEntity<ApiResponse<QuestionResponse>> createQuestion(
            @Valid @RequestBody CreateQuestionRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        QuestionResponse res = questionService.createQuestion(request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    @PostMapping("/passages/{passageId}/questions")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Thêm câu hỏi trực tiếp vào một bài đọc / đoạn hội thoại")
    public ResponseEntity<ApiResponse<QuestionResponse>> createGroupedQuestion(
            @PathVariable Long passageId,
            @Valid @RequestBody CreateGroupedQuestionRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        QuestionResponse res = questionService.createGroupedQuestion(passageId, request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy chi tiết câu hỏi theo ID")
    public ResponseEntity<ApiResponse<QuestionResponse>> getQuestionById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(questionService.getQuestionById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Cập nhật câu hỏi")
    public ResponseEntity<ApiResponse<QuestionResponse>> updateQuestion(
            @PathVariable Long id,
            @Valid @RequestBody UpdateQuestionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(questionService.updateQuestion(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Xóa mềm câu hỏi")
    public ResponseEntity<ApiResponse<Void>> deleteQuestion(@PathVariable Long id) {
        questionService.deleteQuestion(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Tìm kiếm / lọc danh sách câu hỏi trong ngân hàng")
    public ResponseEntity<ApiResponse<PageResponse<QuestionResponse>>> filterQuestions(
            @ModelAttribute QuestionFilterRequest filter,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(questionService.filterQuestions(filter, pageable))));
    }

    @GetMapping("/passage/{passageId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy danh sách các câu hỏi thuộc một bài đọc / đoạn hội thoại")
    public ResponseEntity<ApiResponse<List<QuestionResponse>>> getQuestionsByPassage(@PathVariable Long passageId) {
        return ResponseEntity.ok(ApiResponse.success(questionService.getQuestionsByPassage(passageId)));
    }

    // ==========================================
    // 3. Media Upload (MinIO)
    // ==========================================

    @PostMapping(value = "/media/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Tải lên tệp đa phương tiện (hình ảnh cho Part 1/7 hoặc âm thanh cho Part 1-4)")
    public ResponseEntity<ApiResponse<MediaUploadResponse>> uploadMedia(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "type", defaultValue = "image") String type) {
        String subFolder = "image".equalsIgnoreCase(type) ? "questions/images" : "questions/audio";
        String fileUrl = fileStorageService.uploadMedia(subFolder, file, type);
        MediaUploadResponse response = MediaUploadResponse.builder()
                .fileUrl(fileUrl)
                .originalName(file.getOriginalFilename())
                .mediaType(type.toLowerCase())
                .fileSize(file.getSize())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    // ==========================================
    // 4. Bulk JSON Import
    // ==========================================

    @PostMapping(value = "/import/json", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Import ngân hàng câu hỏi & bộ đề từ tệp questions_and_answers.json")
    public ResponseEntity<ApiResponse<QuestionImportBatchResponse>> importQuestionsFromJson(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "series", defaultValue = "ETS") String series,
            @RequestParam(value = "testNumber", defaultValue = "1") Short testNumber,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "skipExisting", defaultValue = "true") Boolean skipExisting,
            @RequestParam(value = "createTest", defaultValue = "true") Boolean createTest) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        QuestionImportBatchResponse res = importService.importQuestionsFromJson(
                file, series, testNumber, title, skipExisting, createTest, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    // ==========================================
    // 5. Test APIs & Composition
    // ==========================================

    @PostMapping("/tests")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Tạo mới khung đề thi TOEIC")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> createTest(
            @Valid @RequestBody CreateToeicTestRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ToeicTestResponse res = testService.createTest(request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    @PutMapping("/tests/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Cập nhật thông tin cơ bản đề thi (tiêu đề, bộ đề, thời lượng)")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> updateTest(
            @PathVariable Long id,
            @Valid @RequestBody UpdateToeicTestRequest request) {
        ToeicTestResponse res = testService.updateTest(id, request);
        return ResponseEntity.ok(ApiResponse.success(res));
    }

    @PostMapping("/tests/generate-random")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Tạo đề thi mới và sinh câu hỏi ngẫu nhiên theo ma trận cấu hình")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> createAndGenerateRandomTest(
            @Valid @RequestBody CreateRandomTestRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ToeicTestDetailResponse res = testService.createAndGenerateRandomTest(request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    @PostMapping("/tests/{id}/generate-random")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Sinh câu hỏi ngẫu nhiên cho đề thi nháp sẵn có theo ma trận")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> generateRandomTest(
            @PathVariable Long id,
            @RequestBody(required = false) RandomTestGenerateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(testService.generateRandomTest(id, request)));
    }

    @PostMapping("/tests/{id}/questions")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Gán danh sách câu hỏi thủ công vào đề thi")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> addQuestionsToTest(
            @PathVariable Long id,
            @Valid @RequestBody AddTestQuestionsRequest request) {
        return ResponseEntity.ok(ApiResponse.success(testService.addQuestionsToTest(id, request)));
    }

    @DeleteMapping("/tests/{id}/questions/{questionId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Gỡ câu hỏi khỏi đề thi")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> removeQuestionFromTest(
            @PathVariable Long id,
            @PathVariable Long questionId) {
        return ResponseEntity.ok(ApiResponse.success(testService.removeQuestionFromTest(id, questionId)));
    }

    @PutMapping("/tests/{id}/questions/reorder")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Sắp xếp lại thứ tự câu hỏi trong đề thi")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> reorderTestQuestions(
            @PathVariable Long id,
            @Valid @RequestBody ReorderTestQuestionsRequest request) {
        return ResponseEntity.ok(ApiResponse.success(testService.reorderTestQuestions(id, request)));
    }

    @GetMapping("/tests/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy thông tin tổng quan đề thi")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> getTestById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testService.getTestById(id)));
    }

    @GetMapping("/tests/{id}/detail")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy chi tiết đề thi kèm danh sách toàn bộ câu hỏi đã gán")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> getTestDetail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testService.getTestDetail(id)));
    }

    @GetMapping("/tests")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Tìm kiếm / lọc danh sách đề thi")
    public ResponseEntity<ApiResponse<PageResponse<ToeicTestResponse>>> filterTests(
            @ModelAttribute ToeicTestFilterRequest filter,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(testService.filterTests(filter, pageable))));
    }

    @DeleteMapping("/tests/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Xóa mềm đề thi")
    public ResponseEntity<ApiResponse<Void>> deleteTest(@PathVariable Long id) {
        testService.deleteTest(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // ==========================================
    // 6. Test Approval & Publishing Workflow
    // ==========================================

    @PostMapping("/tests/{id}/submit-review")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Gửi đề thi lên phê duyệt (DRAFT/REJECTED -> PENDING_REVIEW)")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> submitReview(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testService.submitReview(id)));
    }

    @PostMapping("/tests/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Phê duyệt đề thi (PENDING_REVIEW -> APPROVED)")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> approveTest(@PathVariable Long id) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(ApiResponse.success(testService.approveTest(id, currentUserId)));
    }

    @PostMapping("/tests/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Từ chối đề thi kèm lý do (PENDING_REVIEW -> REJECTED)")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> rejectTest(
            @PathVariable Long id,
            @Valid @RequestBody RejectTestRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(ApiResponse.success(testService.rejectTest(id, request, currentUserId)));
    }

    @PostMapping("/tests/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Xuất bản đề thi (APPROVED/DRAFT -> PUBLISHED)")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> publishTest(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testService.publishTest(id)));
    }

    @PostMapping("/tests/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lưu trữ đề thi (PUBLISHED/APPROVED -> ARCHIVED)")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> archiveTest(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testService.archiveTest(id)));
    }

    @PostMapping("/tests/{id}/unarchive")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Khôi phục đề thi từ lưu trữ (ARCHIVED -> PUBLISHED)")
    public ResponseEntity<ApiResponse<ToeicTestResponse>> unarchiveTest(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testService.unarchiveTest(id)));
    }

    @GetMapping("/tests/{id}/preview-paper")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Xem trước đề thi theo định dạng học sinh (đã ẩn đáp án và giải thích)")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> getExamPaperPreview(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testService.getExamPaperPreview(id)));
    }

    @PostMapping("/tests/{id}/questions/single")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Thêm một câu hỏi mới trực tiếp vào bài test")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> addSingleQuestionToTest(
            @PathVariable Long id,
            @Valid @RequestBody CreateQuestionRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ToeicTestDetailResponse res = testService.addSingleQuestion(id, request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    @PostMapping("/tests/{id}/questions/grouped")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Thêm một chùm câu hỏi / bài đọc mới trực tiếp vào bài test")
    public ResponseEntity<ApiResponse<ToeicTestDetailResponse>> addGroupedQuestionsToTest(
            @PathVariable Long id,
            @Valid @RequestBody CreatePassageWithQuestionsRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ToeicTestDetailResponse res = testService.addGroupedQuestions(id, request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    @PostMapping(value = "/tests/{id}/import-excel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Import nhanh các câu hỏi từ tệp Excel (.xlsx, .xls) trực tiếp vào bài test")
    public ResponseEntity<ApiResponse<QuestionImportBatchResponse>> importExcelToTest(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        QuestionImportBatchResponse res = importService.importQuestionsFromExcelToTest(id, file, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(res));
    }

    @GetMapping("/tests/excel-template")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Tải về tệp mẫu Excel (.xlsx) chuẩn hóa để soạn câu hỏi")
    public ResponseEntity<byte[]> downloadExcelTemplate() {
        byte[] bytes = importService.generateExcelTemplate();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"toeic_questions_template.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    // ==========================================
    // 6. Test Series (Bộ Đề Thi) APIs
    // ==========================================

    @GetMapping("/series")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy danh sách tất cả bộ đề thi kèm thống kê số đề và ảnh bìa")
    public ResponseEntity<ApiResponse<List<TestSeriesResponse>>> getAllSeries() {
        return ResponseEntity.ok(ApiResponse.success(seriesService.getAllSeries()));
    }

    @GetMapping("/series/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy thông tin chi tiết một bộ đề thi")
    public ResponseEntity<ApiResponse<TestSeriesResponse>> getSeriesById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(seriesService.getSeriesById(id)));
    }

    @PostMapping("/series")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Tạo mới một bộ đề thi")
    public ResponseEntity<ApiResponse<TestSeriesResponse>> createSeries(
            @Valid @RequestBody CreateTestSeriesRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(seriesService.createSeries(request)));
    }

    @PutMapping("/series/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cập nhật thông tin bộ đề thi (tên, mô tả, ảnh bìa)")
    public ResponseEntity<ApiResponse<TestSeriesResponse>> updateSeries(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTestSeriesRequest request) {
        return ResponseEntity.ok(ApiResponse.success(seriesService.updateSeries(id, request)));
    }

    @PutMapping("/series/{id}/image")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cập nhật ảnh bìa bộ đề thi và đồng bộ tự động xuống toàn bộ các đề thi trong bộ")
    public ResponseEntity<ApiResponse<TestSeriesResponse>> updateSeriesImage(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String imageUrl = body.get("imageUrl");
        return ResponseEntity.ok(ApiResponse.success(seriesService.updateSeriesImage(id, imageUrl)));
    }

    @PostMapping(value = "/series/{id}/upload-cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Tải lên tệp ảnh bìa cho bộ đề thi từ máy tính và tự động đồng bộ xuống tất cả test con")
    public ResponseEntity<ApiResponse<TestSeriesResponse>> uploadSeriesCover(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        String fileUrl = fileStorageService.uploadMedia("series/covers", file, "image");
        return ResponseEntity.ok(ApiResponse.success(seriesService.updateSeriesImage(id, fileUrl)));
    }

    @DeleteMapping("/series/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Xóa mềm bộ đề thi")
    public ResponseEntity<ApiResponse<Void>> deleteSeries(@PathVariable Long id) {
        seriesService.deleteSeries(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    // ==========================================
    // 7. Seeding & Analytics APIs
    // ==========================================

    @PostMapping("/seed-test")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Seed 1 đề thi cụ thể từ file JSON (ví dụ: series='ets 2018', testNumber=1)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> seedSingleTest(
            @RequestParam String series,
            @RequestParam short testNumber) {
        Map<String, Object> res = seedService.seedSingleTest(series, testNumber);
        return ResponseEntity.ok(ApiResponse.success(res));
    }

    @PostMapping("/seed-all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Quét và seed toàn bộ 76 bộ đề thi JSON vào database")
    public ResponseEntity<ApiResponse<Map<String, Object>>> seedAllTests() {
        Map<String, Object> res = seedService.seedAllTests();
        return ResponseEntity.ok(ApiResponse.success(res));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Lấy thống kê số lượng đề thi, câu hỏi và passage trong hệ thống")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats() {
        return ResponseEntity.ok(ApiResponse.success(seedService.getStats()));
    }
}
