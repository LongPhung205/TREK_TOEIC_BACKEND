package com.phungvanlong.trektoeic.payment.dto;

import java.util.Map;
import java.util.Collections;
import java.util.LinkedHashMap;

/** Provider-neutral envelope; values contain only provider protocol fields. */
public record PaymentRequest(Map<String, Object> providerData) {
    public PaymentRequest {
        providerData = providerData == null ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(providerData));
    }
}
