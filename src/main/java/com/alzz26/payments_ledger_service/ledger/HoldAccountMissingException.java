package com.alzz26.payments_ledger_service.ledger;

// Thrown when no HOLD account exists for a currency; mapped to 422 by GlobalExceptionHandler
public class HoldAccountMissingException extends RuntimeException{
    private final String currency;

    public HoldAccountMissingException(String currency) {
        super("Hold account missing for currency: " + currency);
        this.currency = currency;
    }

    public String getCurrency() { return this.currency; }
}
