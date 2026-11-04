package com.phungvanlong.trektoeic.account.dto.response;

import com.phungvanlong.trektoeic.account.enums.AuditActionType;
import com.phungvanlong.trektoeic.account.enums.AuditStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountAuditLogResponse {

    private Long id;
    private AuditActionType actionType;
    private String actionDescription;
    private String ipAddress;
    private String userAgent;
    private AuditStatus status;
    private LocalDateTime createdAt;
}

