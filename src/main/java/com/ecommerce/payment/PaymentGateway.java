package com.ecommerce.payment;

import java.math.BigDecimal;

/** Provider abstraction. Never accept card data or trust browser-supplied payment success. */
public interface PaymentGateway {
    String providerCode();
    PaymentSession createCheckout(int orderId, BigDecimal amount, String currency);
    boolean verifyWebhook(String rawPayload, String signature);
    record PaymentSession(String providerReference, String checkoutUrl) {}
}
