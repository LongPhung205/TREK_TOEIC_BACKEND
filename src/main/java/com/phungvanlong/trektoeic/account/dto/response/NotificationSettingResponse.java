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
public class NotificationSettingResponse {

    private boolean notifyScheduleEmail;
    private boolean notifyExamEmail;
    private boolean notifyMarketingEmail;
    private boolean notifyWebPush;
    private LocalDateTime updatedAt;
}
