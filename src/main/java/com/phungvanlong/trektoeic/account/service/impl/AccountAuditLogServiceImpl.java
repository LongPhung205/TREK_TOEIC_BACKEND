package com.phungvanlong.trektoeic.account.service.impl;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.AccountAuditLog;
import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.account.enums.AuditStatus;
import com.phungvanlong.trektoeic.account.repository.AccountAuditLogRepository;
import com.phungvanlong.trektoeic.account.service.AccountAuditLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountAuditLogServiceImpl implements AccountAuditLogService {

    private final AccountAuditLogRepository auditLogRepository;

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(Account account, AuditActionType actionType, String description, String ipAddress, String userAgent, AuditStatus status) {
        try {
            AccountAuditLog logEntry = AccountAuditLog.builder()
                    .account(account)
                    .actionType(actionType)
                    .actionDescription(description)
                    .ipAddress(ipAddress != null ? ipAddress : "0.0.0.0")
                    .userAgent(userAgent != null ? (userAgent.length() > 500 ? userAgent.substring(0, 500) : userAgent) : "Unknown")
                    .status(status != null ? status : AuditStatus.SUCCESS)
                    .createdAt(LocalDateTime.now())
                    .build();

            auditLogRepository.save(logEntry);
            log.info("Recorded security audit log: accountId={}, action={}, status={}", account.getId(), actionType, status);
        } catch (Exception e) {
            log.warn("Failed to write account audit log for accountId={}: {}", account.getId(), e.getMessage());
        }
    }
}

