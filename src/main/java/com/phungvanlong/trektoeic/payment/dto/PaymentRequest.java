package com.phungvanlong.trektoeic.payment.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Provider-neutral envelope; values contain only provider protocol fields. */
public record PaymentRequest(Map<String, Object> providerData) {
    public PaymentRequest {
        providerData = providerData == null ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(providerData));
    }
}
