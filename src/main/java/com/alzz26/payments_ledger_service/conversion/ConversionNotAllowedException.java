package com.alzz26.payments_ledger_service.conversion;

// Thrown when a conversion request breaks a business rule (wrong account type, different owners,
// same currency, amount not above the fee, result rounds to 0); mapped to 422 by GlobalExceptionHandler
public class ConversionNotAllowedException extends RuntimeException {

    public ConversionNotAllowedException(String message) {
        super(message);
    }
}
