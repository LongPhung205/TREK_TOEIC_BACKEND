package com.phungvanlong.trektoeic.account.dto.request;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationSettingRequest {

    private boolean notifyScheduleEmail;
    private boolean notifyExamEmail;
    private boolean notifyMarketingEmail;
    private boolean notifyWebPush;
}

