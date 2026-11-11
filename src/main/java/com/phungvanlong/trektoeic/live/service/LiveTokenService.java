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

import java.util.Optional;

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

        Long teacherId = session.getTeacher() != null ? session.getTeacher().getId() : null;
        Long originalTeacherId = session.getOriginalTeacher() != null ? session.getOriginalTeacher().getId() : null;
        boolean isTeacher = (teacherId != null && teacherId.equals(userId))
                || (originalTeacherId != null && originalTeacherId.equals(userId));

        if (!isTeacher) {
            Optional<CourseEnrollment> enrollment = enrollmentRepository
                    .findByCourseClassIdAndAccountIdAndIsDeletedFalse(session.getCourseClass().getId(), userId);
            if (enrollment.isEmpty()) {
                Account account = accountRepository.findById(userId).orElse(null);
                if (account != null && account.getRole() != null &&
                        account.getRole().getRoleCode() == RoleType.ADMIN) {
                    isTeacher = true;
                } else {
                    throw new AppException(ErrorCode.ACCESS_DENIED, "Học viên chưa đăng ký hoặc không thuộc lớp học này");
                }
            }
        }

        String roomName = session.getLivekitRoomName();
        if (roomName == null || roomName.isBlank()) {
            roomName = session.getCourseClass().getClassCode() + "-SESSION-" + session.getSessionNumber();
            session.setLivekitRoomName(roomName);
            sessionRepository.save(session);
        }

        final String finalRoomName = roomName;
        liveRoomRepository.findBySessionId(sessionId).orElseGet(() ->
                liveRoomRepository.save(LiveRoom.builder()
                        .sessionId(sessionId)
                        .livekitRoomName(finalRoomName)
                        .hostUserId(session.getTeacher().getId())
                        .build())
        );

        String displayName = userProfileRepository.findById(userId)
                .map(UserProfile::getFullName)
                .orElse("User " + userId);

        AccessToken token = new AccessToken(liveKitConfig.getApiKey(), liveKitConfig.getApiSecret());
        token.setName(displayName);
        token.setIdentity(String.valueOf(userId));
        token.setTtl(3600 * 4); // 4 hours
        token.addGrants(
                new RoomJoin(true),
                new RoomName(finalRoomName),
                new CanPublish(true),
                new CanSubscribe(true),
                new CanPublishData(true),
                new RoomAdmin(isTeacher)
        );

        String jwt = token.toJwt();
        log.info("Generated LiveKit token for user {} in session {} (room: {}, isHost: {})",
                userId, sessionId, finalRoomName, isTeacher);

        return LiveTokenResponse.builder()
                .token(jwt)
                .livekitUrl(liveKitConfig.getUrl())
                .roomName(finalRoomName)
                .isHost(isTeacher)
                .participantIdentity(String.valueOf(userId))
                .participantName(displayName)
                .build();
    }
}
