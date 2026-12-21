package com.phungvanlong.trektoeic.live.service;

import lombok.*;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.live.dto.response.ChatMessageResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveParticipantAuditItemResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveRoomStateResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveSessionSummaryResponse;
import com.phungvanlong.trektoeic.live.dto.response.RoomParticipantResponse;
import com.phungvanlong.trektoeic.live.dto.response.RoomRecordingResponse;
import com.phungvanlong.trektoeic.live.dto.response.WhiteboardStateResponse;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomChatMessage;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import com.phungvanlong.trektoeic.live.entity.RoomRecording;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.dto.request.SendChatMessageRequest;
import com.phungvanlong.trektoeic.live.dto.request.UpdateLiveAttendanceRequest;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.RoomChatMessageRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import com.phungvanlong.trektoeic.live.repository.RoomRecordingRepository;
import com.phungvanlong.trektoeic.live.mapper.LiveMapper;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import io.livekit.server.RoomServiceClient;
import livekit.LivekitModels;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveRoomService {

    private final LiveRoomRepository liveRoomRepository;
    private final RoomParticipantRepository participantRepository;
    private final RoomChatMessageRepository chatMessageRepository;
    private final RoomRecordingRepository roomRecordingRepository;
    private final ScheduledSessionRepository sessionRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final ClassAttendanceRepository classAttendanceRepository;
    private final UserProfileRepository userProfileRepository;
    private final AccountRepository accountRepository;
    private final LiveWhiteboardService whiteboardService;
    private final LiveAttendanceService liveAttendanceService;
    private final LiveAttendanceExcelExportService excelExportService;
    private final FileStorageService fileStorageService;
    private final RoomServiceClient roomServiceClient;
    private final LiveMapper liveMapper;

    @Transactional(readOnly = true)
    public LiveRoomStateResponse getRoomState(Long roomId) {
        LiveRoom room = liveRoomRepository.findById(roomId)
            .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        List<RoomParticipant> participants = participantRepository.findByRoomId(roomId);
        List<Long> userIds = participants.stream().map(RoomParticipant::getUserId).toList();

        Map<Long, UserProfile> profileMap = userProfileRepository.findAllById(userIds).stream()
            .collect(Collectors.toMap(UserProfile::getAccountId, p -> p));

        String hostName = userProfileRepository.findById(room.getHostUserId())
            .map(UserProfile::getFullName)
            .orElse("Host");

        List<RoomParticipantResponse> participantResponses = participants.stream()
            .map(p -> liveMapper.toParticipantResponse(p, profileMap.get(p.getUserId()))).toList();

        return liveMapper.toRoomStateResponse(room, hostName, participantResponses);
    }

    @Transactional(readOnly = true)
    public LiveRoomStateResponse getRoomStateBySessionId(Long sessionId) {
        LiveRoom room = liveRoomRepository.findBySessionId(sessionId)
            .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));
        return getRoomState(room.getId());
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getChatMessages(Long roomId) {
        return chatMessageRepository.findByRoomIdOrderBySentAtAsc(roomId).stream()
            .map(liveMapper::toChatMessageResponse).toList();
    }

    @Transactional
    public ChatMessageResponse sendChatMessage(Long roomId, Long senderId, SendChatMessageRequest request) {
        String senderName = userProfileRepository.findById(senderId)
            .map(UserProfile::getFullName)
            .orElse("User " + senderId);

        RoomChatMessage msg = RoomChatMessage.builder()
            .roomId(roomId)
            .senderId(senderId)
            .senderName(senderName)
            .messageType(request.getMessageType() != null ? request.getMessageType() : "TEXT")
            .content(request.getContent())
            .attachmentUrl(request.getAttachmentUrl())
            .build();

        RoomChatMessage saved = chatMessageRepository.save(msg);
        return liveMapper.toChatMessageResponse(saved);
    }

    public WhiteboardStateResponse getWhiteboardState(Long roomId) {
        List<String> strokes = whiteboardService.getStrokes(roomId);
        return liveMapper.toWhiteboardStateResponse(roomId, strokes);
    }

    public void saveWhiteboardStroke(Long roomId, String strokeJson) {
        whiteboardService.saveStroke(roomId, strokeJson);
    }

    public void clearWhiteboard(Long roomId) {
        whiteboardService.clearWhiteboard(roomId);
    }

    // =========================================================================
    // Phase 4: Host Controls, Moderation, Recording & Attendance Audit
    // =========================================================================

    @Transactional
    public LiveSessionSummaryResponse endRoom(Long roomId, Long currentUserId) {
        LiveRoom room = liveRoomRepository.findById(roomId)
            .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        if (!canManageRoom(room, currentUserId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        room.setIsLocked(true);
        room.setIsOpen(false);
        room.setClosedAt(LocalDateTime.now());
        liveRoomRepository.save(room);

        // Finalize attendance
        liveAttendanceService.finalizeRoomAttendance(room);

        // Mark ScheduledSession as COMPLETED
        sessionRepository.findById(room.getSessionId()).ifPresent(session -> {
            session.setStatus(SessionStatus.COMPLETED);
            sessionRepository.save(session);
        });

        // Request LiveKit server to delete room
        try {
            roomServiceClient.deleteRoom(room.getLivekitRoomName()).execute();
        } catch (Exception e) {
            log.warn("Could not delete LiveKit room {}: {}", room.getLivekitRoomName(), e.getMessage());
        }

        return getSessionSummary(room.getSessionId());
    }

    @Transactional
    public LiveRoomStateResponse reopenSession(Long sessionId, Long currentUserId) {
        ScheduledSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new AppException(ErrorCode.CLASS_SESSION_NOT_FOUND));

        Long teacherId = session.getTeacher() != null ? session.getTeacher().getId() : null;
        Long originalTeacherId = session.getOriginalTeacher() != null ? session.getOriginalTeacher().getId() : null;
        UserPrincipal principal = SecurityUtils.getCurrentUserPrincipal();
        boolean isAdmin = principal != null && principal.getRole() == RoleType.ADMIN;
        boolean isAssignedTeacher = principal != null && principal.getRole() == RoleType.TEACHER
            && ((teacherId != null && teacherId.equals(currentUserId))
            || (originalTeacherId != null && originalTeacherId.equals(currentUserId)));
        boolean isTeacherOrAdmin = isAssignedTeacher
            || isAdmin;

        if (!isTeacherOrAdmin) {
            throw new AppException(ErrorCode.ACCESS_DENIED, "Chỉ giảng viên phụ trách hoặc quản trị viên mới có quyền mở lại buổi học");
        }

        session.setStatus(SessionStatus.SCHEDULED);
        sessionRepository.save(session);

        LiveRoom room = liveRoomRepository.findBySessionId(sessionId).orElseGet(() -> {
            String roomName = session.getLivekitRoomName();
            if (roomName == null || roomName.isBlank()) {
                roomName = session.getCourseClass().getClassCode() + "-SESSION-" + session.getSessionNumber();
                session.setLivekitRoomName(roomName);
                sessionRepository.save(session);
            }
            return liveRoomRepository.save(LiveRoom.builder()
                .sessionId(sessionId)
                .livekitRoomName(roomName)
                .hostUserId(session.getTeacher().getId())
                .build());
        });

        room.setIsLocked(false);
        room.setIsOpen(true);
        room.setClosedAt(null);
        liveRoomRepository.save(room);

        log.info("User {} reopened session {} (room: {})", currentUserId, sessionId, room.getLivekitRoomName());
        return getRoomState(room.getId());
    }

    public void muteAll(Long roomId, Long currentUserId) {
        LiveRoom room = liveRoomRepository.findById(roomId)
            .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        if (!canManageRoom(room, currentUserId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        try {
            String payload = "{\"type\":\"mute_all\"}";
            roomServiceClient.sendData(
                room.getLivekitRoomName(),
                payload.getBytes(StandardCharsets.UTF_8),
                LivekitModels.DataPacket.Kind.RELIABLE,
                Collections.emptyList(),
                Collections.emptyList(),
                "system"
            ).execute();
            log.info("Host {} issued mute-all command in room {}", currentUserId, roomId);
        } catch (Exception e) {
            log.warn("Failed to dispatch mute_all via LiveKit: {}", e.getMessage());
        }
    }

    public void kickParticipant(Long roomId, Long currentUserId, String participantIdentity) {
        LiveRoom room = liveRoomRepository.findById(roomId)
            .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        if (!canManageRoom(room, currentUserId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        try {
            roomServiceClient.removeParticipant(room.getLivekitRoomName(), participantIdentity).execute();
            log.info("Host {} kicked participant {} from room {}", currentUserId, participantIdentity, roomId);
        } catch (Exception e) {
            log.warn("Failed to kick participant {} from LiveKit room: {}", participantIdentity, e.getMessage());
        }
    }

    @Transactional
    public RoomRecordingResponse uploadRecording(Long roomId, Long currentUserId, MultipartFile file, Integer durationSeconds) {
        LiveRoom room = liveRoomRepository.findById(roomId)
            .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        if (!canManageRoom(room, currentUserId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        String fileUrl = fileStorageService.uploadFile("recordings", file);
        RoomRecording recording = RoomRecording.builder()
            .roomId(roomId)
            .fileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "recording_" + System.currentTimeMillis() + ".webm")
            .fileUrl(fileUrl)
            .fileSizeBytes(file.getSize())
            .durationSeconds(durationSeconds != null ? durationSeconds : 0)
            .status("READY")
            .build();

        RoomRecording saved = roomRecordingRepository.save(recording);
        room.setIsRecording(true);
        liveRoomRepository.save(room);

        log.info("Uploaded classroom recording {} for room {} (size: {} bytes, duration: {}s)",
            saved.getId(), roomId, file.getSize(), durationSeconds);

        return toRecordingResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RoomRecordingResponse> getRecordings(Long roomId) {
        return roomRecordingRepository.findByRoomIdOrderByCreatedAtDesc(roomId).stream()
            .map(this::toRecordingResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public LiveSessionSummaryResponse getSessionSummary(Long sessionId) {
        ScheduledSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new AppException(ErrorCode.CLASS_SESSION_NOT_FOUND));

        LiveRoom room = liveRoomRepository.findBySessionId(sessionId).orElse(null);
        Long roomId = room != null ? room.getId() : 0L;

        String teacherName = session.getTeacher() != null
            ? userProfileRepository.findById(session.getTeacher().getId())
            .map(UserProfile::getFullName)
            .orElse(session.getTeacher().getEmail())
            : "Giang vien";

        // Fetch enrolled students
        List<CourseEnrollment> enrollments = session.getCourseClass() != null
            ? enrollmentRepository.findByCourseClassIdAndIsDeletedFalse(session.getCourseClass().getId())
            : Collections.emptyList();

        Map<Long, CourseEnrollment> enrolledByAccountId = enrollments.stream()
            .filter(e -> e.getAccountId() != null)
            .collect(Collectors.toMap(CourseEnrollment::getAccountId, e -> e, (e1, e2) -> e1));

        // Fetch participants in room
        List<RoomParticipant> participants = room != null
            ? participantRepository.findByRoomId(roomId)
            : Collections.emptyList();

        Map<Long, RoomParticipant> participantByUserId = participants.stream()
            .collect(Collectors.toMap(RoomParticipant::getUserId, p -> p, (p1, p2) -> p1));

        // Collect all distinct student IDs
        Set<Long> allStudentIds = new LinkedHashSet<>();
        enrolledByAccountId.keySet().forEach(allStudentIds::add);
        participants.stream()
            .filter(p -> "STUDENT".equalsIgnoreCase(p.getRole()))
            .map(RoomParticipant::getUserId)
            .forEach(allStudentIds::add);

        Map<Long, UserProfile> profileMap = userProfileRepository.findAllById(allStudentIds).stream()
            .collect(Collectors.toMap(UserProfile::getAccountId, p -> p));

        Map<Long, Account> accountMap = accountRepository.findAllById(allStudentIds).stream()
            .collect(Collectors.toMap(Account::getId, a -> a));

        List<LiveParticipantAuditItemResponse> auditItems = new ArrayList<>();
        int presentCount = 0;
        int lateCount = 0;
        int leftEarlyCount = 0;
        int absentCount = 0;

        for (Long studentId : allStudentIds) {
            RoomParticipant rp = participantByUserId.get(studentId);
            UserProfile up = profileMap.get(studentId);
            Account acc = accountMap.get(studentId);
            CourseEnrollment enrollment = enrolledByAccountId.get(studentId);

            String fullName = up != null ? up.getFullName()
                : (enrollment != null ? enrollment.getStudentName() : "Hoc vien " + studentId);
            String email = acc != null ? acc.getEmail()
                : (enrollment != null ? enrollment.getStudentEmail() : "");

            String status = rp != null ? rp.getAttendanceStatus() : "ABSENT";
            switch (status.toUpperCase()) {
                case "PRESENT" -> presentCount++;
                case "LATE" -> lateCount++;
                case "LEFT_EARLY" -> leftEarlyCount++;
                default -> absentCount++;
            }

            auditItems.add(liveMapper.toParticipantAuditResponse(rp != null ? rp.getId() : 0L,
                studentId, fullName, email, "STUDENT", rp, status));
        }

        int totalEnrolled = allStudentIds.size();
        double attendanceRate = totalEnrolled > 0
            ? Math.round((double) (presentCount + lateCount + leftEarlyCount) / totalEnrolled * 1000.0) / 10.0
            : 0.0;

        List<RoomRecordingResponse> recordings = room != null
            ? getRecordings(roomId)
            : Collections.emptyList();

        return liveMapper.toSessionSummaryResponse(sessionId, roomId, session, teacherName,
            room != null && Boolean.TRUE.equals(room.getIsRecording()), totalEnrolled,
            presentCount, lateCount, leftEarlyCount, absentCount, attendanceRate, auditItems, recordings);
    }

    @Transactional
    public LiveParticipantAuditItemResponse updateParticipantAttendance(
        Long sessionId,
        Long currentUserId,
        UpdateLiveAttendanceRequest request) {

        ScheduledSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new AppException(ErrorCode.CLASS_SESSION_NOT_FOUND));

        if (session.getTeacher() != null && !session.getTeacher().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        RoomParticipant p = participantRepository.findById(request.getParticipantId())
            .orElseThrow(() -> new AppException(ErrorCode.ATTENDANCE_NOT_FOUND));

        p.setAttendanceStatus(request.getStatus().toUpperCase());
        if (request.getNote() != null) {
            p.setNote(request.getNote());
        }
        RoomParticipant saved = participantRepository.save(p);

        // Synchronize with class_attendances table
        if (session.getCourseClass() != null) {
            classAttendanceRepository.findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(
                session.getCourseClass().getId(), p.getUserId(), session.getSessionNumber()
            ).ifPresent(ca -> {
                try {
                    ca.setStatus(AttendanceStatus.valueOf(request.getStatus().toUpperCase()));
                } catch (Exception ignored) {
                }
                if (request.getNote() != null) {
                    ca.setNotes(request.getNote());
                }
                classAttendanceRepository.save(ca);
            });
        }

        String fullName = userProfileRepository.findById(saved.getUserId())
            .map(UserProfile::getFullName)
            .orElse("Hoc vien " + saved.getUserId());
        String email = accountRepository.findById(saved.getUserId())
            .map(Account::getEmail)
            .orElse("");

        return liveMapper.toParticipantAuditResponse(saved, fullName, email);
    }

    @Transactional(readOnly = true)
    public byte[] exportAttendanceSummary(Long sessionId) {
        LiveSessionSummaryResponse summary = getSessionSummary(sessionId);
        return excelExportService.exportSessionAttendance(summary);
    }

    private boolean canManageRoom(LiveRoom room, Long userId) {
        UserPrincipal principal = SecurityUtils.getCurrentUserPrincipal();
        if (principal == null) return false;
        if (principal.getRole() == RoleType.ADMIN) return true;
        if (principal.getRole() != RoleType.TEACHER) return false;
        if (room.getHostUserId().equals(userId)) return true;
        return sessionRepository.findById(room.getSessionId())
            .map(session -> (session.getTeacher() != null && userId.equals(session.getTeacher().getId()))
                || (session.getOriginalTeacher() != null && userId.equals(session.getOriginalTeacher().getId())))
            .orElse(false);
    }

    private RoomRecordingResponse toRecordingResponse(RoomRecording r) {
        return liveMapper.toRecordingResponse(r);
    }

    @Transactional(readOnly = true)
    public ScheduledSessionResponse getActiveSessionForClass(Long classId) {
        List<ScheduledSession> sessions = sessionRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(classId);
        if (sessions.isEmpty()) {
            throw new AppException(ErrorCode.CLASS_SESSION_NOT_FOUND, "Không tìm thấy buổi học nào cho lớp học này");
        }
        LocalDate today = LocalDate.now();
        ScheduledSession target = sessions.stream()
            .filter(s -> s.getSessionDate().isEqual(today) && s.getStatus() != SessionStatus.CANCELLED)
            .findFirst()
            .orElseGet(() ->
                sessions.stream()
                    .filter(s -> s.getStatus() == SessionStatus.SCHEDULED)
                    .findFirst()
                    .orElse(sessions.get(0))
            );

        return toScheduledSessionResponse(target);
    }

    @Transactional(readOnly = true)
    public List<ScheduledSessionResponse> getClassSessions(Long classId) {
        List<ScheduledSession> sessions = sessionRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(classId);
        return sessions.stream().map(this::toScheduledSessionResponse).toList();
    }

    @Transactional(readOnly = true)
    public ScheduledSessionResponse getSessionByClassAndNumber(Long classId, Integer sessionNumber) {
        List<ScheduledSession> sessions = sessionRepository
            .findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(classId);
        if (sessions.isEmpty()) {
            throw new AppException(ErrorCode.CLASS_SESSION_NOT_FOUND, "Không tìm thấy buổi học nào cho lớp học này");
        }
        ScheduledSession target = sessions.stream()
            .filter(s -> s.getSessionNumber() != null && s.getSessionNumber().equals(sessionNumber))
            .findFirst()
            .orElse(sessions.get(0));
        return toScheduledSessionResponse(target);
    }

    private ScheduledSessionResponse toScheduledSessionResponse(ScheduledSession target) {
        String teacherName = target.getTeacher() != null && target.getTeacher().getUserProfile() != null
            ? target.getTeacher().getUserProfile().getFullName()
            : (target.getTeacher() != null ? target.getTeacher().getEmail() : null);

        return liveMapper.toScheduledSessionResponse(target, teacherName);
    }
}
