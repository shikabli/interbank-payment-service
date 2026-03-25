package com.bank.interbank_payment_service.repository;

import com.bank.interbank_payment_service.domain.PaymentOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentOutboxRepository extends JpaRepository<PaymentOutbox, UUID> {
    Optional<PaymentOutbox> findByIdempotencyKey(String idempotencyKey);
}
