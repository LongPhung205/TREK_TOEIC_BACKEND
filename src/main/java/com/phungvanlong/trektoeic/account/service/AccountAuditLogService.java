package com.phungvanlong.trektoeic.account.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.account.enums.AuditStatus;

public interface AccountAuditLogService {

    void log(Account account, AuditActionType actionType, String description, String ipAddress, String userAgent, AuditStatus status);
}

