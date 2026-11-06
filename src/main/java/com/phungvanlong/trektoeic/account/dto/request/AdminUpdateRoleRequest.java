package com.phungvanlong.trektoeic.account.dto.request;

import com.phungvanlong.trektoeic.account.enums.RoleType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUpdateRoleRequest {

    @NotNull(message = "{validation.not_null}")
    private RoleType role;
}
