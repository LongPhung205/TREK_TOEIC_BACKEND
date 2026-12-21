package com.phungvanlong.trektoeic.account.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUpdateStatusRequest {

    @NotNull(message = "{validation.not_null}")
    private AccountStatus status;

    private String reason;
}
