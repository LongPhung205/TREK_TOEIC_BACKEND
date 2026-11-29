package com.phungvanlong.trektoeic.ai.repository;

import com.phungvanlong.trektoeic.ai.entity.ConversationMessage;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<ConversationMessage, ConversationMessage.Key> {
    List<ConversationMessage> findTop6ByConversationIdOrderByPositionDesc(UUID conversationId);

    @Modifying
    @Query("delete from ConversationMessage m where m.conversationId in :conversationIds")
    int deleteByConversationIds(@Param("conversationIds") List<UUID> conversationIds);
}
