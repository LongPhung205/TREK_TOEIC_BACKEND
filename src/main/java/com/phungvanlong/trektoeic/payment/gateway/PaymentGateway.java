package com.phungvanlong.trektoeic.payment.gateway;

import com.phungvanlong.trektoeic.payment.dto.PaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentResponse;

import java.io.IOException;

/** Provider adapter for starting a payment using a normalized internal request. */
public interface PaymentGateway {
    String methodCode();

    PaymentResponse createPayment(PaymentRequest request) throws IOException, InterruptedException;
}
