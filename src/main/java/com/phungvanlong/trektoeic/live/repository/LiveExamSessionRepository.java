package com.phungvanlong.trektoeic.live.repository;

import com.phungvanlong.trektoeic.live.entity.LiveExamSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LiveExamSessionRepository extends JpaRepository<LiveExamSession, Long> {
    Optional<LiveExamSession> findFirstByRoomIdAndStatusOrderByStartedAtDesc(Long roomId, String status);
    Optional<LiveExamSession> findFirstByRoomIdOrderByStartedAtDesc(Long roomId);
}
