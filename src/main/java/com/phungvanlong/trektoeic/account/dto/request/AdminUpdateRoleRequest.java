package com.phungvanlong.trektoeic.account.dto.request;

import com.phungvanlong.trektoeic.account.enums.RoleType;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUpdateRoleRequest {

    @NotNull(message = "Vai trò không được để trống")
    private RoleType role;
}

