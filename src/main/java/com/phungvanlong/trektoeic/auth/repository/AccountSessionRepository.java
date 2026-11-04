package com.phungvanlong.trektoeic.auth.repository;

import com.phungvanlong.trektoeic.auth.entity.AccountSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountSessionRepository extends JpaRepository<AccountSession, Long> {

    Optional<AccountSession> findByRefreshTokenHashAndIsRevokedFalse(String refreshTokenHash);

    List<AccountSession> findByAccountIdAndIsRevokedFalseOrderByLastActiveAtDesc(Long accountId);

    Optional<AccountSession> findByIdAndAccountId(Long id, Long accountId);

    List<AccountSession> findByAccountIdAndIsRevokedFalse(Long accountId);
}

