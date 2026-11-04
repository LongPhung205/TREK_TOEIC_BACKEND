package com.phungvanlong.trektoeic.account.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_notification_setting")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserNotificationSetting implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "notify_schedule_email", nullable = false)
    @Builder.Default
    private boolean notifyScheduleEmail = true;

    @Column(name = "notify_exam_email", nullable = false)
    @Builder.Default
    private boolean notifyExamEmail = true;

    @Column(name = "notify_marketing_email", nullable = false)
    @Builder.Default
    private boolean notifyMarketingEmail = false;

    @Column(name = "notify_web_push", nullable = false)
    @Builder.Default
    private boolean notifyWebPush = true;

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();
}

