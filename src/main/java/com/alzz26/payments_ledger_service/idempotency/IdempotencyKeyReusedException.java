package com.alzz26.payments_ledger_service.idempotency;

/**
 * IdempotencyKeyReusedException
 */
public class IdempotencyKeyReusedException extends RuntimeException{
    private final String key;

    public IdempotencyKeyReusedException(String key) {
        super("Idempotency key was already used for a different request: " + key);
        this.key = key;
    }

    public String getKey() { return this.key; }
}
