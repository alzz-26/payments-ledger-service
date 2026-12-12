package com.alzz26.payments_ledger_service.conversion;

// Thrown when an account's balance is lower than the amount requested; mapped to 422 by GlobalExceptionHandler
public class InsufficientFundsException extends RuntimeException {
    private final Long accountId;
    private final long balance;
    private final long requested;

    public InsufficientFundsException(Long accountId, long balance, long requested) {
        super("Account " + accountId + " has balance " + balance + " but " + requested + " was requested.");
        this.accountId = accountId;
        this.balance = balance;
        this.requested = requested;
    }

    public Long getAccountId() { return accountId; }
    public long getBalance() { return balance; }
    public long getRequested() { return requested; }
}
