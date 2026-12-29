package com.alzz26.payments_ledger_service.ledger;

public class HoldAccountMissingException extends RuntimeException{
    private final String currency;

    public HoldAccountMissingException(String currency) {
        super("Hold account missing for currency: " + currency);
        this.currency = currency;
    }

    public String getCurrency() { return this.currency; }
}
