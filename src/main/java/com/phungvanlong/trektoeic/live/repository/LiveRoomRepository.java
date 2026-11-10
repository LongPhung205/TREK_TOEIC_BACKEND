package com.phungvanlong.trektoeic.live.repository;

import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LiveRoomRepository extends JpaRepository<LiveRoom, Long> {

    Optional<LiveRoom> findBySessionId(Long sessionId);

    Optional<LiveRoom> findByLivekitRoomName(String livekitRoomName);

    boolean existsBySessionId(Long sessionId);
}

