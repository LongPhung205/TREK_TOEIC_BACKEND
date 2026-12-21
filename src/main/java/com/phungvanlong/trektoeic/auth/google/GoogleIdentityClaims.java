package com.phungvanlong.trektoeic.auth.google;

import lombok.*;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class GoogleIdentityClaims {
    String subject;
    String email;
    boolean emailVerified;
    String fullName;
    String pictureUrl;
}
