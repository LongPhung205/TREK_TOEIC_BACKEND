package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.config.LiveKitConfig;
import com.phungvanlong.trektoeic.live.dto.response.LiveTokenResponse;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import io.livekit.server.AccessToken;
import io.livekit.server.CanPublish;
import io.livekit.server.CanPublishData;
import io.livekit.server.CanSubscribe;
import io.livekit.server.RoomAdmin;
import io.livekit.server.RoomJoin;
import io.livekit.server.RoomName;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveTokenService {

    private final LiveKitConfig liveKitConfig;
    private final ScheduledSessionRepository sessionRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final UserProfileRepository userProfileRepository;
    private final LiveRoomRepository liveRoomRepository;
    private final AccountRepository accountRepository;

    @Transactional
    public LiveTokenResponse generateToken(Long sessionId, Long userId) {
        ScheduledSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_SESSION_NOT_FOUND));
        RoleType role = getRole(userId);
        boolean isHost = isSessionHost(session, userId, role);
        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new AppException(ErrorCode.LIVE_QUIZ_NOT_ACTIVE);
        }
        if (role == RoleType.STUDENT) {
            if (enrollmentRepository.findByCourseClassIdAndAccountIdAndIsDeletedFalse(
                    session.getCourseClass().getId(), userId).isEmpty()) {
                throw new AppException(ErrorCode.ACCESS_DENIED, "Học viên chưa đăng ký hoặc không thuộc lớp học này");
            }
        } else if (!isHost) {
            throw new AppException(ErrorCode.ACCESS_DENIED, "Chỉ học viên của lớp, giảng viên phụ trách hoặc quản trị viên mới được vào phòng");
        }

        LiveRoom liveRoom = liveRoomRepository.findBySessionId(sessionId).orElse(null);
        if (liveRoom == null && isHost) {
            liveRoom = createRoom(session, userId);
        }
        if (liveRoom == null || Boolean.TRUE.equals(liveRoom.getIsLocked())) {
            throw new AppException(ErrorCode.LIVE_ROOM_NOT_OPEN);
        }
        if (!isHost && !Boolean.TRUE.equals(liveRoom.getIsOpen())) {
            throw new AppException(ErrorCode.LIVE_ROOM_NOT_OPEN);
        }

        String roomName = liveRoom.getLivekitRoomName();

        String displayName = userProfileRepository.findById(userId)
                .map(UserProfile::getFullName)
                .orElse("User " + userId);

        AccessToken token = new AccessToken(liveKitConfig.getApiKey(), liveKitConfig.getApiSecret());
        token.setName(displayName);
        token.setIdentity(String.valueOf(userId));
        token.setTtl(3600 * 4); // 4 hours
        token.addGrants(
                new RoomJoin(true),
                new RoomName(roomName),
                new CanPublish(true),
                new CanSubscribe(true),
                new CanPublishData(true),
                new RoomAdmin(isHost)
        );

        String jwt = token.toJwt();
        log.info("Generated LiveKit token for user {} in session {} (room: {}, isHost: {})",
                userId, sessionId, roomName, isHost);

        return LiveTokenResponse.builder()
                .token(jwt)
                .livekitUrl(liveKitConfig.getUrl())
                .roomName(roomName)
                .isHost(isHost)
                .participantIdentity(String.valueOf(userId))
                .participantName(displayName)
                .build();
    }

    @Transactional
    public void openSession(Long sessionId, Long userId) {
        ScheduledSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_SESSION_NOT_FOUND));
        RoleType role = getRole(userId);
        if (!isSessionHost(session, userId, role)) {
            throw new AppException(ErrorCode.ACCESS_DENIED, "Chỉ giảng viên phụ trách hoặc quản trị viên mới được mở buổi học");
        }
        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new AppException(ErrorCode.LIVE_QUIZ_NOT_ACTIVE);
        }

        LiveRoom room = liveRoomRepository.findBySessionId(sessionId).orElseGet(() -> createRoom(session, userId));
        if (Boolean.TRUE.equals(room.getIsLocked())) {
            throw new AppException(ErrorCode.LIVE_ROOM_NOT_OPEN);
        }
        room.setIsOpen(true);
        liveRoomRepository.save(room);
    }

    private LiveRoom createRoom(ScheduledSession session, Long openerUserId) {
        String roomName = session.getLivekitRoomName();
        if (roomName == null || roomName.isBlank()) {
            roomName = session.getCourseClass().getClassCode() + "-SESSION-" + session.getSessionNumber();
            session.setLivekitRoomName(roomName);
            sessionRepository.save(session);
        }
        Long hostId = session.getTeacher() != null ? session.getTeacher().getId()
                : session.getOriginalTeacher() != null ? session.getOriginalTeacher().getId() : openerUserId;
        return liveRoomRepository.save(LiveRoom.builder()
                .sessionId(session.getId())
                .livekitRoomName(roomName)
                .hostUserId(hostId)
                .isOpen(false)
                .build());
    }

    private RoleType getRole(Long userId) {
        Account account = accountRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (account.getRole() == null || account.getRole().getRoleCode() == null) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }
        RoleType role = account.getRole().getRoleCode();
        if (role != RoleType.STUDENT && role != RoleType.TEACHER && role != RoleType.ADMIN) {
            throw new AppException(ErrorCode.ACCESS_DENIED, "Tài khoản không có quyền tham gia phòng học");
        }
        return role;
    }

    private boolean isSessionHost(ScheduledSession session, Long userId, RoleType role) {
        if (role == RoleType.ADMIN) return true;
        if (role != RoleType.TEACHER) return false;
        Long teacherId = session.getTeacher() != null ? session.getTeacher().getId() : null;
        Long originalTeacherId = session.getOriginalTeacher() != null ? session.getOriginalTeacher().getId() : null;
        return userId.equals(teacherId) || userId.equals(originalTeacherId);
    }
}
