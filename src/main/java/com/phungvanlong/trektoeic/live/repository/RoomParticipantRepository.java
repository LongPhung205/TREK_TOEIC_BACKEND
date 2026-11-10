package com.phungvanlong.trektoeic.live.repository;

import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomParticipantRepository extends JpaRepository<RoomParticipant, Long> {

    Optional<RoomParticipant> findByRoomIdAndUserId(Long roomId, Long userId);

    boolean existsByRoomIdAndUserId(Long roomId, Long userId);

    List<RoomParticipant> findByRoomId(Long roomId);

    List<RoomParticipant> findByRoomIdAndRole(Long roomId, String role);

    @Modifying
    @Query("UPDATE RoomParticipant p SET p.totalDurationSeconds = p.totalDurationSeconds + :delta, p.lastLeaveTime = :leaveTime, p.updatedAt = CURRENT_TIMESTAMP WHERE p.roomId = :roomId AND p.userId = :userId")
    int addDurationAndUpdateLeaveTime(
        @Param("roomId") Long roomId,
        @Param("userId") Long userId,
        @Param("delta") int delta,
        @Param("leaveTime") LocalDateTime leaveTime
    );
}

