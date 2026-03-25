package com.bank.interbank_payment_service.dto;

import com.bank.interbank_payment_service.domain.PaymentStatus;

import java.io.Serializable;
import java.util.UUID;

public class TransferResponse implements Serializable {
    private UUID transferId;
    private PaymentStatus status;
    private String networkReference;

    public TransferResponse() {}

    public TransferResponse(UUID transferId, PaymentStatus status) {
        this.transferId = transferId;
        this.status = status;
    }

    public UUID getTransferId() { return transferId; }
    public void setTransferId(UUID transferId) { this.transferId = transferId; }

    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }

    public String getNetworkReference() { return networkReference; }
    public void setNetworkReference(String networkReference) { this.networkReference = networkReference; }
}
