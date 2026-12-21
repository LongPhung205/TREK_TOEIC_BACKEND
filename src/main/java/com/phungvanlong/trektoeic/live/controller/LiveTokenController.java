package com.phungvanlong.trektoeic.live.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.live.dto.response.LiveTokenResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.live.service.LiveTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;

@Slf4j
@RestController
@RequestMapping("/live")
@RequiredArgsConstructor
@Tag(name = "LiveKit Virtual Classroom", description = "Các API Phòng học tương tác trực tuyến (PH01 - PH04)")
public class LiveTokenController {

    private final LiveTokenService liveTokenService;

    @PostMapping("/sessions/{sessionId}/token")
    @Operation(summary = "Lấy token tham gia phòng học trực tuyến LiveKit")
    public ResponseEntity<ApiResponse<LiveTokenResponse>> getToken(@PathVariable Long sessionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        LiveTokenResponse response = liveTokenService.generateToken(sessionId, userId);
        return ResponseEntity.ok(ApiResponse.success("Lấy token phòng học thành công", response));
    }

    @PostMapping("/sessions/{sessionId}/open")
    @Operation(summary = "Giảng viên phụ trách hoặc quản trị viên mở buổi học trực tuyến")
    public ResponseEntity<ApiResponse<Void>> openSession(@PathVariable Long sessionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        liveTokenService.openSession(sessionId, userId);
        return ResponseEntity.ok(ApiResponse.success("Buổi học đã mở", null));
    }
}

