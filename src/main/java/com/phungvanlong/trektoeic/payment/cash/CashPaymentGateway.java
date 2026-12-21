package com.phungvanlong.trektoeic.payment.cash;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.payment.entity.PaymentMethod;
import com.phungvanlong.trektoeic.payment.repository.PaymentMethodRepository;
import com.phungvanlong.trektoeic.payment.dto.PaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentResponse;
import com.phungvanlong.trektoeic.payment.gateway.PaymentGateway;
import org.springframework.stereotype.Service;

/** Resolves the locally managed cash payment method. */
@Service
@RequiredArgsConstructor
public class CashPaymentGateway implements PaymentGateway {

    private final PaymentMethodRepository methodRepository;

    @Override
    public String methodCode() {
        return "CASH";
    }

    @Override
    public PaymentResponse createPayment(PaymentRequest request) {
        return PaymentResponse.checkoutUrl(null);
    }

    public PaymentMethod getOrCreatePaymentMethod() {
        return methodRepository.findByMethodCode("CASH")
                .orElseGet(() -> methodRepository.save(PaymentMethod.builder()
                        .methodCode("CASH")
                        .methodName("Thanh toán tiền mặt tại quầy")
                        .iconUrl("/assets/icons/cash.svg")
                        .isActive(true)
                        .build()));
    }
}
