package com.alzz26.payments_ledger_service.transfer;

// Thrown when a status change isn't allowed, e.g. FAILED to COMPLETED; mapped to 409 by GlobalExceptionHandler
public class InvalidTransferStateException extends RuntimeException {
    private final Long transferId;
    private final TransferStatus currentStatus;
    private final TransferStatus nextStatus;

    public InvalidTransferStateException(Long transferId, TransferStatus currentStatus, TransferStatus nextStatus) {
        super("Status cannot be changed from " + currentStatus + " to " + nextStatus + " for the transfer id: " + transferId);
        this.transferId = transferId;
        this.currentStatus = currentStatus;
        this.nextStatus = nextStatus;
    }

    public Long getTransferId() { return this.transferId; }
    public TransferStatus getCurrentStatus() { return this.currentStatus; }
    public TransferStatus getNextStatus() { return this.nextStatus; }
}
