package com.phungvanlong.trektoeic.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.phungvanlong.trektoeic.payment.exception.PaymentException;
import com.phungvanlong.trektoeic.payment.gateway.PaymentGateway;
import com.phungvanlong.trektoeic.payment.gateway.PaymentGatewayRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaymentGatewayRegistryTest {

    @Test
    void findsGatewayByCaseInsensitiveMethodCode() {
        PaymentGateway gateway = gateway("PAYOS");
        PaymentGatewayRegistry registry = new PaymentGatewayRegistry(List.of(gateway));

        assertSame(gateway, registry.require("payos"));
    }

    @Test
    void rejectsUnsupportedMethodCode() {
        PaymentGatewayRegistry registry = new PaymentGatewayRegistry(List.of(gateway("SEPAY")));

        assertThrows(PaymentException.class, () -> registry.require("UNKNOWN"));
    }

    @Test
    void rejectsDuplicateMethodCodesAtRegistration() {
        assertThrows(IllegalStateException.class, () -> new PaymentGatewayRegistry(List.of(
                gateway("PAYOS"), gateway("payos"))));
    }

    private PaymentGateway gateway(String methodCode) {
        PaymentGateway gateway = mock(PaymentGateway.class);
        when(gateway.methodCode()).thenReturn(methodCode);
        return gateway;
    }
}
