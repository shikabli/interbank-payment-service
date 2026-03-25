package com.bank.interbank_payment_service.service;

import com.bank.interbank_payment_service.domain.OutboxEvent;
import com.bank.interbank_payment_service.domain.PaymentOutbox;
import com.bank.interbank_payment_service.domain.PaymentStatus;
import com.bank.interbank_payment_service.dto.TransferRequest;
import com.bank.interbank_payment_service.dto.TransferResponse;
import com.bank.interbank_payment_service.repository.OutboxEventRepository;
import com.bank.interbank_payment_service.repository.PaymentOutboxRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final PaymentOutboxRepository paymentRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public PaymentService(PaymentOutboxRepository paymentRepository, 
                          OutboxEventRepository outboxEventRepository,
                          ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public TransferResponse processTransfer(String idempotencyKey, TransferRequest request) {
        // Fallback check if idempotency key already exists in DB (e.g., if cache expired but DB has it)
        Optional<PaymentOutbox> existing = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            PaymentOutbox outbox = existing.get();
            return new TransferResponse(outbox.getTransferId(), outbox.getStatus());
        }

        PaymentOutbox payment = new PaymentOutbox();
        payment.setTransferId(UUID.randomUUID());
        payment.setIdempotencyKey(idempotencyKey);
        payment.setAmount(request.getAmount());
        payment.setCurrency(request.getCurrency());
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setDestinationAccount(request.getDestination().getRoutingNumber() + "-" + request.getDestination().getAccountNumber());
        
        paymentRepository.save(payment);

        OutboxEvent event = new OutboxEvent();
        event.setTopic("out.payments");
        event.setKey(payment.getTransferId().toString());
        
        try {
            event.setPayload(objectMapper.writeValueAsString(payment));
        } catch (JacksonException e) {
            throw new RuntimeException("Failed to serialize payment event", e);
        }
        
        outboxEventRepository.save(event);

        return new TransferResponse(payment.getTransferId(), payment.getStatus());
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> getAllPayments() {
        return paymentRepository.findAll().stream()
                .map(payment -> new TransferResponse(payment.getTransferId(), payment.getStatus()))
                .collect(Collectors.toList());
    }

    @Transactional
    public Optional<TransferResponse> updatePaymentStatus(UUID transferId, PaymentStatus status) {
        return paymentRepository.findById(transferId)
                .map(payment -> {
                    payment.setStatus(status);
                    payment.setUpdatedAt(java.time.ZonedDateTime.now());
                    paymentRepository.save(payment);
                    return new TransferResponse(payment.getTransferId(), payment.getStatus());
                });
    }
}
