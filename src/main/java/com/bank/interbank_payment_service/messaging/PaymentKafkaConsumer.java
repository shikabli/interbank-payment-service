package com.bank.interbank_payment_service.messaging;

import com.bank.interbank_payment_service.domain.PaymentOutbox;
import com.bank.interbank_payment_service.domain.PaymentStatus;
import com.bank.interbank_payment_service.repository.PaymentOutboxRepository;
import com.bank.interbank_payment_service.service.IdempotencyService;
import com.bank.interbank_payment_service.dto.TransferResponse;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
public class PaymentKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentKafkaConsumer.class);

    private final PaymentOutboxRepository paymentRepository;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public PaymentKafkaConsumer(PaymentOutboxRepository paymentRepository, 
                                IdempotencyService idempotencyService,
                                ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "in.payment.status", groupId = "payment-group")
    @Transactional
    public void consumeStatusUpdate(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            String transferIdStr = root.path("transfer_id").asString();
            String statusStr = root.path("status").asString();
            String networkRef = root.path("network_reference").asString(null);

            if (transferIdStr == null || transferIdStr.isEmpty()) return;

            UUID transferId = UUID.fromString(transferIdStr);
            PaymentStatus newStatus = PaymentStatus.valueOf(statusStr);

            Optional<PaymentOutbox> paymentOpt = paymentRepository.findById(transferId);
            if (paymentOpt.isPresent()) {
                PaymentOutbox payment = paymentOpt.get();
                payment.setStatus(newStatus);
                paymentRepository.save(payment);

                // Update fast cache
                TransferResponse response = new TransferResponse(transferId, newStatus);
                response.setNetworkReference(networkRef);
                idempotencyService.cacheResponse(payment.getIdempotencyKey(), response);

                log.info("Updated payment {} to status {}", transferId, newStatus);
            } else {
                log.warn("Received status update for unknown transfer: {}", transferId);
            }
        } catch (Exception e) {
            log.error("Failed to process incoming payment status: {}", payload, e);
            throw new RuntimeException("Error processing status update", e);
        }
    }
}
