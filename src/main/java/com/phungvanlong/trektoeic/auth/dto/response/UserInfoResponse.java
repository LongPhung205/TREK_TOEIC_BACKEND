package com.phungvanlong.trektoeic.auth.dto.response;

import com.phungvanlong.trektoeic.account.enums.RoleType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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

