package com.ecommerce.payment;

/** Explicitly reports that no online provider is configured; COD remains available. */
public final class PaymentConfiguration {
    private PaymentConfiguration() {}
    public static boolean onlinePaymentsEnabled() {
        String provider = System.getenv("SHOPSPHERE_PAYMENT_PROVIDER");
        return provider != null && !provider.isBlank()
                && System.getenv("SHOPSPHERE_PAYMENT_SECRET") != null
                && !System.getenv("SHOPSPHERE_PAYMENT_SECRET").isBlank();
    }
}
