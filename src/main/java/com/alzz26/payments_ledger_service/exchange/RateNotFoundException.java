package com.alzz26.payments_ledger_service.exchange;

// Thrown when no exchange rate exists for a base -> quote pair; mapped to 404 by GlobalExceptionHandler
public class RateNotFoundException extends RuntimeException {
    private final String base;
    private final String quote;
    
    public RateNotFoundException(String base, String quote) {
        super("Exchange rate for " + base + " to " + quote + " not found.");
        this.base = base;
        this.quote = quote;
    }

    public String getBaseCurrency() {
        return base;
    }

    public String getQuoteCurrency() {
        return quote;
    }
}
