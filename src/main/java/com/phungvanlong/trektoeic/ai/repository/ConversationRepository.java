package com.phungvanlong.trektoeic.ai.repository;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.phungvanlong.trektoeic.ai.entity.Conversation;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    Optional<Conversation> findByIdAndAccountIdAndExpiresAtAfter(UUID id, long accountId, Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Conversation c where c.id = :id and c.accountId = :accountId and c.expiresAt > :now")
    Optional<Conversation> findForUpdate(@Param("id") UUID id, @Param("accountId") long accountId,
                                         @Param("now") Instant now);

    List<Conversation> findByExpiresAtLessThanEqualOrderByExpiresAt(Instant now, Pageable pageable);
}
