package com.phungvanlong.trektoeic.payment.gateway;

import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookResult;

public interface PaymentWebhookGateway extends PaymentGateway {
    PaymentWebhookResult verifyWebhook(PaymentWebhookRequest request);
}
