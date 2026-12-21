package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.Gender;
import com.phungvanlong.trektoeic.account.enums.RoleType;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAccountItemResponse {

    private Long id;
    private String email;
    private String phoneNumber;
    private RoleType role;
    private AccountStatus statusAccount;
    private String fullName;
    private Gender gender;
    private String avatarUrl;
    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    private int failedAttempts;
    private LocalDateTime lockUntil;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
