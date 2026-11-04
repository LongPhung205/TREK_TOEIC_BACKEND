package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;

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

