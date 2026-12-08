package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.dto.request.SendChatMessageRequest;
import com.phungvanlong.trektoeic.live.dto.request.UpdateLiveAttendanceRequest;
import com.phungvanlong.trektoeic.live.dto.response.*;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomChatMessage;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import com.phungvanlong.trektoeic.live.entity.RoomRecording;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.RoomChatMessageRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import com.phungvanlong.trektoeic.live.repository.RoomRecordingRepository;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import io.livekit.server.RoomServiceClient;
import livekit.LivekitModels;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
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

        List<RoomParticipantResponse> participantResponses = participants.stream().map(p -> {
            UserProfile up = profileMap.get(p.getUserId());
            return RoomParticipantResponse.builder()
                    .id(p.getId())
                    .userId(p.getUserId())
                    .fullName(up != null ? up.getFullName() : "User " + p.getUserId())
                    .avatarUrl(up != null ? up.getAvatarUrl() : null)
                    .role(p.getRole())
                    .firstJoinTime(p.getFirstJoinTime())
                    .lastLeaveTime(p.getLastLeaveTime())
                    .totalDurationSeconds(p.getTotalDurationSeconds())
                    .attendanceStatus(p.getAttendanceStatus())
                    .note(p.getNote())
                    .build();
        }).toList();

        return LiveRoomStateResponse.builder()
                .id(room.getId())
                .sessionId(room.getSessionId())
                .livekitRoomName(room.getLivekitRoomName())
                .hostUserId(room.getHostUserId())
                .hostName(hostName)
                .isLocked(room.getIsLocked())
                .isRecording(room.getIsRecording())
                .activeFeature(room.getActiveFeature())
                .participants(participantResponses)
                .build();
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
                .map(m -> ChatMessageResponse.builder()
                        .id(m.getId())
                        .roomId(m.getRoomId())
                        .senderId(m.getSenderId())
                        .senderName(m.getSenderName())
                        .messageType(m.getMessageType())
                        .content(m.getContent())
                        .attachmentUrl(m.getAttachmentUrl())
                        .sentAt(m.getSentAt())
                        .build())
                .toList();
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
        return ChatMessageResponse.builder()
                .id(saved.getId())
                .roomId(saved.getRoomId())
                .senderId(saved.getSenderId())
                .senderName(saved.getSenderName())
                .messageType(saved.getMessageType())
                .content(saved.getContent())
                .attachmentUrl(saved.getAttachmentUrl())
                .sentAt(saved.getSentAt())
                .build();
    }

    public WhiteboardStateResponse getWhiteboardState(Long roomId) {
        List<String> strokes = whiteboardService.getStrokes(roomId);
        return WhiteboardStateResponse.builder()
                .roomId(roomId)
                .strokes(strokes)
                .build();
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

            auditItems.add(LiveParticipantAuditItemResponse.builder()
                    .id(rp != null ? rp.getId() : 0L)
                    .userId(studentId)
                    .fullName(fullName)
                    .email(email)
                    .role("STUDENT")
                    .firstJoinTime(rp != null ? rp.getFirstJoinTime() : null)
                    .lastLeaveTime(rp != null ? rp.getLastLeaveTime() : null)
                    .totalDurationSeconds(rp != null ? rp.getTotalDurationSeconds() : 0)
                    .attendanceStatus(status)
                    .note(rp != null ? rp.getNote() : null)
                    .build());
        }

        int totalEnrolled = allStudentIds.size();
        double attendanceRate = totalEnrolled > 0
                ? Math.round((double) (presentCount + lateCount + leftEarlyCount) / totalEnrolled * 1000.0) / 10.0
                : 0.0;

        List<RoomRecordingResponse> recordings = room != null
                ? getRecordings(roomId)
                : Collections.emptyList();

        return LiveSessionSummaryResponse.builder()
                .sessionId(sessionId)
                .roomId(roomId)
                .sessionNumber(session.getSessionNumber())
                .classId(session.getCourseClass() != null ? session.getCourseClass().getId() : null)
                .classCode(session.getCourseClass() != null ? session.getCourseClass().getClassCode() : "")
                .className(session.getCourseClass() != null ? session.getCourseClass().getClassName() : "")
                .sessionDate(session.getSessionDate())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .teacherId(session.getTeacher() != null ? session.getTeacher().getId() : null)
                .teacherName(teacherName)
                .sessionStatus(session.getStatus().name())
                .isRecording(room != null && Boolean.TRUE.equals(room.getIsRecording()))
                .totalEnrolled(totalEnrolled)
                .presentCount(presentCount)
                .lateCount(lateCount)
                .leftEarlyCount(leftEarlyCount)
                .absentCount(absentCount)
                .attendanceRate(attendanceRate)
                .participants(auditItems)
                .recordings(recordings)
                .build();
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
                } catch (Exception ignored) {}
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

        return LiveParticipantAuditItemResponse.builder()
                .id(saved.getId())
                .userId(saved.getUserId())
                .fullName(fullName)
                .email(email)
                .role(saved.getRole())
                .firstJoinTime(saved.getFirstJoinTime())
                .lastLeaveTime(saved.getLastLeaveTime())
                .totalDurationSeconds(saved.getTotalDurationSeconds())
                .attendanceStatus(saved.getAttendanceStatus())
                .note(saved.getNote())
                .build();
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
        return RoomRecordingResponse.builder()
                .id(r.getId())
                .roomId(r.getRoomId())
                .fileName(r.getFileName())
                .fileUrl(r.getFileUrl())
                .fileSizeBytes(r.getFileSizeBytes())
                .durationSeconds(r.getDurationSeconds())
                .status(r.getStatus())
                .createdAt(r.getCreatedAt())
                .build();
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

        return ScheduledSessionResponse.builder()
                .id(target.getId())
                .classId(target.getCourseClass() != null ? target.getCourseClass().getId() : null)
                .classCode(target.getCourseClass() != null ? target.getCourseClass().getClassCode() : null)
                .className(target.getCourseClass() != null ? target.getCourseClass().getClassName() : null)
                .learningFormat(target.getCourseClass() != null ? target.getCourseClass().getLearningFormat() : null)
                .sessionNumber(target.getSessionNumber())
                .sessionDate(target.getSessionDate())
                .startTime(target.getStartTime())
                .endTime(target.getEndTime())
                .teacherId(target.getTeacher() != null ? target.getTeacher().getId() : null)
                .teacherName(teacherName)
                .sessionType(target.getSessionType())
                .status(target.getStatus())
                .livekitRoomName(target.getLivekitRoomName())
                .note(target.getNote())
                .build();
    }
}
