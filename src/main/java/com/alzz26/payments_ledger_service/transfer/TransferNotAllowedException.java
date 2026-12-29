package com.alzz26.payments_ledger_service.transfer;

// Thrown when a transfer breaks a rule (same owner, non-USER account, different currencies); mapped to 422 by GlobalExceptionHandler
public class TransferNotAllowedException extends RuntimeException{

    public TransferNotAllowedException(String message) {
        super(message);
    }
}
