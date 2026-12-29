package com.alzz26.payments_ledger_service.transfer;

public class TransferNotAllowedException extends RuntimeException{

    public TransferNotAllowedException(String message) {
        super(message);
    }
}
