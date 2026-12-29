package com.alzz26.payments_ledger_service.ledger;

/**
 * Kinds of account.
 * USER   - a customer's account.
 * SYSTEM - the counterparty account for one currency (money coming in from outside).
 * FEE - collects conversion fees for one currency.
 * HOLD - holds money temporarily during transfers.
 */
public enum AccountType {
    USER,
    SYSTEM,
    FEE,
    HOLD,
}
