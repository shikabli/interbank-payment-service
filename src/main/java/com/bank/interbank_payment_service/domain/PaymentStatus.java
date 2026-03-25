package com.bank.interbank_payment_service.domain;

public enum PaymentStatus {
    INITIATED,
    VALIDATED,
    SENT_TO_NETWORK,
    NETWORK_ACKNOWLEDGED,
    SETTLED,
    REJECTED
}
