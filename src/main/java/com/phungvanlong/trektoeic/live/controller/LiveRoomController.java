package com.phungvanlong.trektoeic.live.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.live.dto.response.ChatMessageResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveParticipantAuditItemResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveRoomStateResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveSessionSummaryResponse;
import com.phungvanlong.trektoeic.live.dto.response.RoomRecordingResponse;
import com.phungvanlong.trektoeic.live.dto.response.WhiteboardStateResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.live.dto.request.SendChatMessageRequest;
import com.phungvanlong.trektoeic.live.dto.request.UpdateLiveAttendanceRequest;
import com.phungvanlong.trektoeic.live.service.LiveRoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/live")
@RequiredArgsConstructor
@Tag(name = "LiveKit Virtual Classroom", description = "Các API Quản lý trạng thái phòng học, chat, bảng trắng, điều khiển Host và kiểm toán điểm danh")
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

    @GetMapping("/classes/{classId}/active-session")
    @Operation(summary = "Lấy ca học hiện tại hoặc sắp tới của lớp học để vào phòng LiveKit")
    public ResponseEntity<ApiResponse<ScheduledSessionResponse>> getActiveSessionForClass(@PathVariable Long classId) {
        ScheduledSessionResponse response = liveRoomService.getActiveSessionForClass(classId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/classes/{classId}/sessions")
    @Operation(summary = "Lấy danh sách các buổi học của lớp cho Live Virtual Classroom")
    public ResponseEntity<ApiResponse<List<ScheduledSessionResponse>>> getClassSessions(@PathVariable Long classId) {
        List<ScheduledSessionResponse> sessions = liveRoomService.getClassSessions(classId);
        return ResponseEntity.ok(ApiResponse.success(sessions));
    }

    @GetMapping("/classes/{classId}/sessions/{sessionNumber}")
    @Operation(summary = "Lấy thông tin ca học theo số thứ tự buổi học để vào phòng")
    public ResponseEntity<ApiResponse<ScheduledSessionResponse>> getSessionByClassAndNumber(
            @PathVariable Long classId,
            @PathVariable Integer sessionNumber) {
        ScheduledSessionResponse response = liveRoomService.getSessionByClassAndNumber(classId, sessionNumber);
        return ResponseEntity.ok(ApiResponse.success(response));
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

    // =========================================================================
    // Phase 4: Host Controls & Moderation
    // =========================================================================

    @PostMapping("/rooms/{roomId}/end")
    @Operation(summary = "Giáo viên kết thúc buổi học, khóa phòng và chốt chuyên cần (PH04)")
    public ResponseEntity<ApiResponse<LiveSessionSummaryResponse>> endRoom(@PathVariable Long roomId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        LiveSessionSummaryResponse summary = liveRoomService.endRoom(roomId, userId);
        return ResponseEntity.ok(ApiResponse.success("Buổi học đã kết thúc và chốt dữ liệu chuyên cần", summary));
    }

    @PostMapping("/sessions/{sessionId}/reopen")
    @Operation(summary = "Mở lại phòng học trực tuyến và chuyển trạng thái buổi học về SCHEDULED")
    public ResponseEntity<ApiResponse<LiveRoomStateResponse>> reopenSession(@PathVariable Long sessionId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        LiveRoomStateResponse state = liveRoomService.reopenSession(sessionId, userId);
        return ResponseEntity.ok(ApiResponse.success("Mở lại buổi học thành công", state));
    }

    @PostMapping("/rooms/{roomId}/mute-all")
    @Operation(summary = "Giáo viên tắt mic tất cả học viên trong phòng")
    public ResponseEntity<ApiResponse<Void>> muteAll(@PathVariable Long roomId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        liveRoomService.muteAll(roomId, userId);
        return ResponseEntity.ok(ApiResponse.success("Đã phát lệnh tắt mic toàn thể học viên", null));
    }

    @PostMapping("/rooms/{roomId}/kick/{participantIdentity}")
    @Operation(summary = "Giáo viên mời học viên rời khỏi phòng học")
    public ResponseEntity<ApiResponse<Void>> kickParticipant(
            @PathVariable Long roomId,
            @PathVariable String participantIdentity) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        liveRoomService.kickParticipant(roomId, userId, participantIdentity);
        return ResponseEntity.ok(ApiResponse.success("Đã mời học viên rời khỏi phòng", null));
    }

    // =========================================================================
    // Phase 4: Recording Upload & Audit Summary (PH04)
    // =========================================================================

    @PostMapping("/rooms/{roomId}/recordings")
    @Operation(summary = "Tải lên bản ghi bài giảng (Client MediaRecorder) lên MinIO")
    public ResponseEntity<ApiResponse<RoomRecordingResponse>> uploadRecording(
            @PathVariable Long roomId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "durationSeconds", required = false) Integer durationSeconds) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        RoomRecordingResponse response = liveRoomService.uploadRecording(roomId, userId, file, durationSeconds);
        return ResponseEntity.ok(ApiResponse.success("Bản ghi bài học đã được lưu trữ", response));
    }

    @GetMapping("/rooms/{roomId}/recordings")
    @Operation(summary = "Lấy danh sách bản ghi video bài học trong phòng")
    public ResponseEntity<ApiResponse<List<RoomRecordingResponse>>> getRecordings(@PathVariable Long roomId) {
        List<RoomRecordingResponse> recordings = liveRoomService.getRecordings(roomId);
        return ResponseEntity.ok(ApiResponse.success(recordings));
    }

    @GetMapping("/sessions/{sessionId}/summary")
    @Operation(summary = "Lấy báo cáo kiểm toán điểm danh và chuyên cần sau buổi học (PH04)")
    public ResponseEntity<ApiResponse<LiveSessionSummaryResponse>> getSessionSummary(@PathVariable Long sessionId) {
        LiveSessionSummaryResponse summary = liveRoomService.getSessionSummary(sessionId);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    @PutMapping("/sessions/{sessionId}/summary/attendance")
    @Operation(summary = "Giáo viên điều chỉnh thủ công trạng thái điểm danh học viên (PH04)")
    public ResponseEntity<ApiResponse<LiveParticipantAuditItemResponse>> updateParticipantAttendance(
            @PathVariable Long sessionId,
            @Valid @RequestBody UpdateLiveAttendanceRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        LiveParticipantAuditItemResponse response = liveRoomService.updateParticipantAttendance(sessionId, userId, request);
        return ResponseEntity.ok(ApiResponse.success("Đã cập nhật trạng thái điểm danh", response));
    }

    @GetMapping("/sessions/{sessionId}/summary/export")
    @Operation(summary = "Xuất báo cáo điểm danh buổi học trực tuyến dạng file Excel (.xlsx)")
    public ResponseEntity<byte[]> exportAttendanceSummary(@PathVariable Long sessionId) {
        byte[] excelBytes = liveRoomService.exportAttendanceSummary(sessionId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"BaoCaoDiemDanh_Buoi" + sessionId + ".xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }
}
