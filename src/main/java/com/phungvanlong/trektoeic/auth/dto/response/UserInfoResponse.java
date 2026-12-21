package com.phungvanlong.trektoeic.auth.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.account.enums.RoleType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserInfoResponse {

    private Long id;
    private String email;
    private String phoneNumber;
    private RoleType role;
    private String fullName;
    private String avatarUrl;
    private Integer targetScore;
}

