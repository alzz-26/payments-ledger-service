package com.alzz26.payments_ledger_service.ledger;

// Thrown when no FEE account exists for a currency; mapped to 422 by GlobalExceptionHandler
public class FeeAccountMissingException extends RuntimeException {
    private final String currency;

    public FeeAccountMissingException(String currency) {
        super("Fee account missing with currency: " + currency);
        this.currency = currency;
    }

    public String getCurrency() {
        return currency;
    }
}
