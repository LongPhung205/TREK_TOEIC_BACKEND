package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountSessionResponse {

    private Long id;
    private String deviceName;
    private String browser;
    private String os;
    private String ipAddress;
    private String location;
    private LocalDateTime lastActiveAt;
    private LocalDateTime expiresAt;
    private boolean isCurrentSession;
}

