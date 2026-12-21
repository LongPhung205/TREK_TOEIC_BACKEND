package com.phungvanlong.trektoeic.live.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizAnswerResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizPollResultResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.live.dto.request.CreateLiveQuizRequest;
import com.phungvanlong.trektoeic.live.dto.request.SubmitQuizAnswerRequest;
import com.phungvanlong.trektoeic.live.service.LiveQuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;

@Slf4j
@RestController
@RequestMapping("/live/rooms/{roomId}/quiz")
@RequiredArgsConstructor
@Tag(name = "LiveKit TOEIC Quiz", description = "Các API tạo bài trắc nghiệm nhanh TOEIC Part 1-4, nộp bài và bình chọn realtime")
public class LiveQuizController {

    private final LiveQuizService liveQuizService;

    @PostMapping
    @Operation(summary = "Giáo viên khởi tạo phiên trắc nghiệm TOEIC nhanh trong phòng")
    public ResponseEntity<ApiResponse<LiveQuizResponse>> createQuiz(
            @PathVariable Long roomId,
            @Valid @RequestBody CreateLiveQuizRequest request) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        if (teacherId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        LiveQuizResponse response = liveQuizService.createQuiz(roomId, teacherId, request);
        return ResponseEntity.ok(ApiResponse.success("Phiên trắc nghiệm TOEIC đã được tạo", response));
    }

    @GetMapping("/active")
    @Operation(summary = "Lấy câu hỏi trắc nghiệm đang hoạt động trong phòng")
    public ResponseEntity<ApiResponse<LiveQuizResponse>> getActiveQuiz(@PathVariable Long roomId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        LiveQuizResponse response = liveQuizService.getActiveQuiz(roomId, currentUserId)
                .orElse(null);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{quizId}/answer")
    @Operation(summary = "Học viên nộp đáp án câu hỏi trắc nghiệm")
    public ResponseEntity<ApiResponse<LiveQuizAnswerResponse>> submitAnswer(
            @PathVariable Long roomId,
            @PathVariable Long quizId,
            @Valid @RequestBody SubmitQuizAnswerRequest request) {
        Long studentId = SecurityUtils.getCurrentUserId();
        if (studentId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        LiveQuizAnswerResponse response = liveQuizService.submitAnswer(roomId, quizId, studentId, request);
        return ResponseEntity.ok(ApiResponse.success("Đã ghi nhận đáp án của bạn", response));
    }

    @GetMapping("/{quizId}/results")
    @Operation(summary = "Xem kết quả bình chọn và phân bổ đáp án câu hỏi")
    public ResponseEntity<ApiResponse<LiveQuizPollResultResponse>> getPollResults(
            @PathVariable Long roomId,
            @PathVariable Long quizId) {
        LiveQuizPollResultResponse response = liveQuizService.getPollResults(roomId, quizId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{quizId}/close")
    @Operation(summary = "Giáo viên kết thúc phiên trắc nghiệm và chốt kết quả")
    public ResponseEntity<ApiResponse<LiveQuizPollResultResponse>> closeQuiz(
            @PathVariable Long roomId,
            @PathVariable Long quizId) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        if (teacherId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        LiveQuizPollResultResponse response = liveQuizService.closeQuiz(roomId, quizId, teacherId);
        return ResponseEntity.ok(ApiResponse.success("Phiên trắc nghiệm đã kết thúc", response));
    }
}
