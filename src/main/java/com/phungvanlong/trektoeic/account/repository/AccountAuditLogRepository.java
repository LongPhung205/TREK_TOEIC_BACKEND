package com.phungvanlong.trektoeic.account.repository;

import com.phungvanlong.trektoeic.account.entity.AccountAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountAuditLogRepository extends JpaRepository<AccountAuditLog, Long>, JpaSpecificationExecutor<AccountAuditLog> {
    Page<AccountAuditLog> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable);
}

