package com.phungvanlong.trektoeic.live.repository;

import com.phungvanlong.trektoeic.live.entity.RoomRecording;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRecordingRepository extends JpaRepository<RoomRecording, Long> {

    List<RoomRecording> findByRoomIdOrderByCreatedAtDesc(Long roomId);

    Optional<RoomRecording> findFirstByRoomIdAndStatusOrderByCreatedAtDesc(Long roomId, String status);
}

