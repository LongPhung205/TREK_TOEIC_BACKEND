package com.phungvanlong.trektoeic.account.dto.request;

import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUpdateStatusRequest {

    @NotNull(message = "Trạng thái tài khoản không được để trống")
    private AccountStatus status;

    private String reason;
}

