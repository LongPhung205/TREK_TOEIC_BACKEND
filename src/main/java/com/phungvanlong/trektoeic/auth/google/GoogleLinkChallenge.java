package com.phungvanlong.trektoeic.auth.google;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoogleLinkChallenge {
    private Long accountId;
    private String subject;
    private String email;
    private String fullName;
    private String pictureUrl;
    private String otpHash;
    private long expiresAtEpochSecond;
    private int attempts;
}
