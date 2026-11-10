package com.phungvanlong.trektoeic.live.controller;

import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.live.dto.request.SendChatMessageRequest;
import com.phungvanlong.trektoeic.live.dto.response.ChatMessageResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveRoomStateResponse;
import com.phungvanlong.trektoeic.live.dto.response.WhiteboardStateResponse;
import com.phungvanlong.trektoeic.live.service.LiveRoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/live")
@RequiredArgsConstructor
@Tag(name = "LiveKit Virtual Classroom", description = "Các API Quản lý trạng thái phòng học, chat, bảng trắng")
public class LiveRoomController {

    private final LiveRoomService liveRoomService;

    @GetMapping("/rooms/{roomId}")
    @Operation(summary = "Lấy trạng thái phòng học và danh sách người tham gia")
    public ResponseEntity<ApiResponse<LiveRoomStateResponse>> getRoomState(@PathVariable Long roomId) {
        LiveRoomStateResponse state = liveRoomService.getRoomState(roomId);
        return ResponseEntity.ok(ApiResponse.success(state));
    }

    @GetMapping("/sessions/{sessionId}/room")
    @Operation(summary = "Lấy trạng thái phòng học theo sessionId")
    public ResponseEntity<ApiResponse<LiveRoomStateResponse>> getRoomStateBySessionId(@PathVariable Long sessionId) {
        LiveRoomStateResponse state = liveRoomService.getRoomStateBySessionId(sessionId);
        return ResponseEntity.ok(ApiResponse.success(state));
    }

    @GetMapping("/rooms/{roomId}/chat")
    @Operation(summary = "Lấy lịch sử tin nhắn chat trong phòng học")
    public ResponseEntity<ApiResponse<List<ChatMessageResponse>>> getChatMessages(@PathVariable Long roomId) {
        List<ChatMessageResponse> messages = liveRoomService.getChatMessages(roomId);
        return ResponseEntity.ok(ApiResponse.success(messages));
    }

    @PostMapping("/rooms/{roomId}/chat")
    @Operation(summary = "Gửi tin nhắn chat vào phòng học")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> sendChatMessage(
            @PathVariable Long roomId,
            @Valid @RequestBody SendChatMessageRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        ChatMessageResponse response = liveRoomService.sendChatMessage(roomId, userId, request);
        return ResponseEntity.ok(ApiResponse.success("Tin nhắn đã gửi", response));
    }

    @GetMapping("/rooms/{roomId}/whiteboard")
    @Operation(summary = "Lấy trạng thái bảng trắng hiện tại từ Redis (khi F5 hoặc vào muộn)")
    public ResponseEntity<ApiResponse<WhiteboardStateResponse>> getWhiteboardState(@PathVariable Long roomId) {
        WhiteboardStateResponse state = liveRoomService.getWhiteboardState(roomId);
        return ResponseEntity.ok(ApiResponse.success(state));
    }

    @PostMapping("/rooms/{roomId}/whiteboard/stroke")
    @Operation(summary = "Lưu một nét vẽ bảng trắng vào Redis")
    public ResponseEntity<ApiResponse<Void>> saveWhiteboardStroke(
            @PathVariable Long roomId,
            @RequestBody Map<String, String> body) {
        String strokeJson = body != null ? body.get("stroke") : null;
        if (strokeJson != null && !strokeJson.isBlank()) {
            liveRoomService.saveWhiteboardStroke(roomId, strokeJson);
        }
        return ResponseEntity.ok(ApiResponse.success("Nét vẽ đã lưu", null));
    }

    @DeleteMapping("/rooms/{roomId}/whiteboard")
    @Operation(summary = "Xóa toàn bộ nét vẽ bảng trắng trong phòng")
    public ResponseEntity<ApiResponse<Void>> clearWhiteboard(@PathVariable Long roomId) {
        liveRoomService.clearWhiteboard(roomId);
        return ResponseEntity.ok(ApiResponse.success("Bảng trắng đã được xóa", null));
    }
}

