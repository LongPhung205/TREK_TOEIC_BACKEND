package com.phungvanlong.trektoeic.payment.gateway;

import lombok.*;
import com.phungvanlong.trektoeic.payment.exception.PaymentException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Slf4j
public class PaymentGatewayRegistry {

    private final Map<String, PaymentGateway> gateways;

    public PaymentGatewayRegistry(List<PaymentGateway> gateways) {
        this.gateways = gateways.stream().collect(Collectors.toUnmodifiableMap(
                gateway -> normalize(gateway.methodCode()),
                Function.identity(),
                (first, duplicate) -> {
                    throw new IllegalStateException("Duplicate payment gateway code: " + first.methodCode());
                }));
        log.info("Registered payment gateways: {}", this.gateways.keySet());
    }

    public PaymentGateway require(String methodCode) {
        PaymentGateway gateway = gateways.get(normalize(methodCode));
        if (gateway == null) throw new PaymentException("Unsupported payment method: " + methodCode);
        return gateway;
    }

    public <T extends PaymentGateway> T require(String methodCode, Class<T> gatewayType) {
        PaymentGateway gateway = require(methodCode);
        if (!gatewayType.isInstance(gateway)) {
            throw new IllegalStateException("Registered gateway " + methodCode + " has unexpected type " + gateway.getClass().getName());
        }
        return gatewayType.cast(gateway);
    }

    private String normalize(String methodCode) {
        return methodCode == null ? "" : methodCode.trim().toUpperCase(Locale.ROOT);
    }
}
