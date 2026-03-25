package com.bank.interbank_payment_service.controller;

import com.bank.interbank_payment_service.dto.TransferRequest;
import com.bank.interbank_payment_service.dto.TransferResponse;
import com.bank.interbank_payment_service.service.IdempotencyService;
import com.bank.interbank_payment_service.service.PaymentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.bank.interbank_payment_service.domain.PaymentStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/v1/transfers")
public class PaymentController {
    
    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final IdempotencyService idempotencyService;
    private final PaymentService paymentService;

    public PaymentController(IdempotencyService idempotencyService, PaymentService paymentService) {
        this.idempotencyService = idempotencyService;
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> initiateTransfer(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TransferRequest request) {

        // 1. Fast path: check if we already have a successful response cached
        Optional<TransferResponse> cachedResponse = idempotencyService.getCachedResponse(idempotencyKey);
        if (cachedResponse.isPresent()) {
            log.info("Returning cached transfer response for key: {}", idempotencyKey);
            return ResponseEntity.ok(cachedResponse.get());
        }

        // 2. Distributed Lock to prevent duplicate concurrent processing
        boolean acquired = idempotencyService.acquireLock(idempotencyKey);
        if (!acquired) {
            log.warn("Concurrent request detected for idempotency key: {}", idempotencyKey);
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        try {
            // 3. Process the transfer (database + outbox event)
            TransferResponse response = paymentService.processTransfer(idempotencyKey, request);
            
            // 4. Cache successful result
            idempotencyService.cacheResponse(idempotencyKey, response);
            
            return ResponseEntity.accepted().body(response);

        } finally {
            // 5. Release Lock
            idempotencyService.releaseLock(idempotencyKey);
        }
    }

    @GetMapping("/{transferId}/status")
    public ResponseEntity<TransferResponse> getTransferStatus(@PathVariable("transferId") String transferId) {
        // Look up by transferId in cache
        Optional<TransferResponse> response = idempotencyService.getResponseByTransferId(transferId);
        
        return response.map(ResponseEntity::ok)
                .orElseGet(() -> {
                    // Fallback to DB if cache expired could go here (omitted for brevity, design says "Served directly from Redis")
                    log.warn("Transfer status not found in cache for id: {}", transferId);
                    return ResponseEntity.notFound().build();
                });
    }

    @GetMapping
    public ResponseEntity<List<TransferResponse>> getAllTransfers() {
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @PatchMapping("/{transferId}/status")
    public ResponseEntity<TransferResponse> updateTransferStatus(
            @PathVariable("transferId") UUID transferId,
            @RequestParam("status") PaymentStatus status) {
        
        return paymentService.updatePaymentStatus(transferId, status)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
