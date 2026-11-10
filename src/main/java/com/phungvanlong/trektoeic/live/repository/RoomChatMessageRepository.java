package com.phungvanlong.trektoeic.live.repository;

import com.phungvanlong.trektoeic.live.entity.RoomChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomChatMessageRepository extends JpaRepository<RoomChatMessage, Long> {

    List<RoomChatMessage> findByRoomIdOrderBySentAtAsc(Long roomId);

    List<RoomChatMessage> findByRoomIdOrderBySentAtDesc(Long roomId, Pageable pageable);
}

