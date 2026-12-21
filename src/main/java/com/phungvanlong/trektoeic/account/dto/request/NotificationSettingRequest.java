package com.phungvanlong.trektoeic.account.dto.request;

import lombok.*;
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
public class NotificationSettingRequest {

    private boolean notifyScheduleEmail;
    private boolean notifyExamEmail;
    private boolean notifyMarketingEmail;
    private boolean notifyWebPush;
}
