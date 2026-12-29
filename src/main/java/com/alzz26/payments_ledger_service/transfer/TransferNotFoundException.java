package com.alzz26.payments_ledger_service.transfer;

public class TransferNotFoundException extends RuntimeException{
    private final Long id;
    
    public TransferNotFoundException(Long id) {
        super("Transfer not found with ID: " + id);
        this.id = id;
    }

    public Long getId() { return this.id; }
}
