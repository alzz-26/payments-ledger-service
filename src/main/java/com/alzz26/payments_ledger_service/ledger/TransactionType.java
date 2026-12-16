package com.alzz26.payments_ledger_service.ledger;

/**
 * Kinds of ledger transaction.
 * DEPOSIT - money added to a user account from the SYSTEM account.
 * CONVERSION - money transferred from one currency account to a different currency account.
 * TRANSFER - money transferred from one user account to another account of same currency.
 */
public enum TransactionType {
    DEPOSIT,
    CONVERSION,
    TRANSFER,
}
