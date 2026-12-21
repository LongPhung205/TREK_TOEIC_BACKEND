package com.phungvanlong.trektoeic.auth.dto.response;

import lombok.*;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class GoogleLoginResult {
    State state;
    UserInfoResponse user;
    String challengeId;
    String maskedEmail;

    public enum State { AUTHENTICATED, LINK_REQUIRED }
}
