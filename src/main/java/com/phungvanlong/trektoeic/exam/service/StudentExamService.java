package com.phungvanlong.trektoeic.exam.service;

import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptProgressResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptResultResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptReviewResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.exam.dto.response.MyAttemptItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.PartStatDto;
import com.phungvanlong.trektoeic.exam.dto.response.StudentExamTestItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.StudentResultsSummaryResponse;
import com.phungvanlong.trektoeic.live.entity.LiveExamSession;
import java.util.List;
import com.phungvanlong.trektoeic.exam.dto.request.SaveProgressRequest;
import com.phungvanlong.trektoeic.exam.dto.request.StartPracticeRequest;
import com.phungvanlong.trektoeic.exam.dto.request.StartTestRequest;
import com.phungvanlong.trektoeic.exam.dto.request.SubmitAttemptRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;

public interface StudentExamService {

    /**
     * TT01: Lấy danh sách các bộ đề thi đã xuất bản (PUBLISHED) kèm bộ lọc theo bộ sách, từ khóa và trạng thái làm bài.
     */
    Page<StudentExamTestItemResponse> getAvailableTests(String series, String statusFilter, String keyword, Pageable pageable);

    /**
     * TT01 / TT02: Lấy thông tin tổng quan của một đề thi trước khi bắt đầu.
     */
    StudentExamTestItemResponse getTestOverview(Long testId);

    /**
     * TT02 -> TT03: Bắt đầu hoặc tiếp tục một lượt thi chính thức (Full Test / Mini Test).
     */
    AttemptStartResponse startExamAttempt(Long testId);

    /**
     * TT02 -> TT03: Bắt đầu hoặc tiếp tục một lượt thi với tuỳ chọn chế độ (Full Test hoặc Luyện theo Part).
     */
    AttemptStartResponse startExamAttempt(Long testId, StartTestRequest request);

    AttemptStartResponse startLiveExamAttempt(LiveExamSession session);

    /**
     * TT04 -> TT03: Bắt đầu chế độ "Luyện lại câu sai" cho một nhóm câu hỏi cụ thể.
     */
    AttemptStartResponse startPracticeAttempt(StartPracticeRequest request);

    AttemptStartResponse startRemediationPractice(Long planId, Long dayId, List<Long> questionIds);

    AttemptStartResponse startRemediationFullTest(Long planId, Long dayId, Long testId);

    AttemptStartResponse getInProgressAttemptStart(Long attemptId);

    /**
     * TT03: Khôi phục tiến độ làm bài khi học viên reload trang (F5) hoặc đổi thiết bị.
     */
    AttemptProgressResponse resumeAttempt(Long attemptId);

    /**
     * TT03: Tự động lưu đáp án tạm vào Redis (Auto-save).
     */
    void saveProgress(Long attemptId, SaveProgressRequest request);

    /**
     * TT03 -> TT04: Nộp bài thi, chấm điểm tự động và quy đổi điểm chuẩn TOEIC.
     */
    AttemptResultResponse submitAttempt(Long attemptId, SubmitAttemptRequest request);

    /**
     * TT04: Lấy bảng điểm tổng kết và phân tích tỷ lệ đúng theo từng Part (1 - 7).
     */
    AttemptResultResponse getAttemptResult(Long attemptId);

    /** TT04: Detailed, evidence-based weakness statistics for a completed attempt. */
    AttemptDiagnosticResponse getAttemptDiagnostic(Long attemptId);

    /**
     * TT05: Xem lại chi tiết từng câu hỏi, đáp án đã chọn, đáp án đúng, transcript và lời giải.
     */
    AttemptReviewResponse getAttemptReview(Long attemptId);

    /**
     * Lấy lịch sử các lượt thi đã hoàn thành của học viên hiện tại.
     */
    Page<MyAttemptItemResponse> getMyAttempts(Pageable pageable);

    Page<MyAttemptItemResponse> getMyAttempts(Pageable pageable, String category, LocalDate fromDate, LocalDate toDate, String keyword);

    StudentResultsSummaryResponse getMyResultsSummary();

    List<PartStatDto> getMyAllAttemptPartStats();
}
