package com.phungvanlong.trektoeic.live.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveExamLeaderboardResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveExamSessionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.live.dto.request.CreateLiveExamSessionRequest;
import com.phungvanlong.trektoeic.live.service.LiveExamService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/live/rooms/{roomId}/exam-session")
@RequiredArgsConstructor
public class LiveExamController {
    private final LiveExamService liveExamService;

    @PostMapping
    public ResponseEntity<ApiResponse<LiveExamSessionResponse>> launch(
            @PathVariable Long roomId, @Valid @RequestBody CreateLiveExamSessionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(liveExamService.launch(roomId, request)));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<LiveExamSessionResponse>> getActive(@PathVariable Long roomId) {
        return ResponseEntity.ok(ApiResponse.success(liveExamService.getActive(roomId)));
    }

    @PostMapping("/{sessionId}/start")
    public ResponseEntity<ApiResponse<AttemptStartResponse>> start(
            @PathVariable Long roomId, @PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.success(liveExamService.start(roomId, sessionId)));
    }

    @PostMapping("/{sessionId}/cancel")
    public ResponseEntity<ApiResponse<LiveExamSessionResponse>> cancel(
            @PathVariable Long roomId, @PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.success(liveExamService.cancel(roomId, sessionId)));
    }

    @GetMapping("/{sessionId}/leaderboard")
    public ResponseEntity<ApiResponse<LiveExamLeaderboardResponse>> leaderboard(
            @PathVariable Long roomId, @PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.success(liveExamService.leaderboard(roomId, sessionId)));
    }
}
