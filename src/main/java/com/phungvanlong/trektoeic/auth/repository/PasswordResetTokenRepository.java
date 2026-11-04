package com.phungvanlong.trektoeic.auth.repository;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.auth.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenAndIsUsedFalse(String token);

    @Modifying
    @Query("UPDATE PasswordResetToken p SET p.isUsed = true WHERE p.account = :account AND p.isUsed = false")
    void invalidateActiveTokensByAccount(@Param("account") Account account);
}
