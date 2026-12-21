package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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
