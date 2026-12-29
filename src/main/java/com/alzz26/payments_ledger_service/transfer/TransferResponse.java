package com.alzz26.payments_ledger_service.transfer;

import java.time.Instant;

// Response body for every transfer endpoint; amount is in minor units, times are in UTC
public record TransferResponse(
    Long id,
    Long fromAccountId,
    Long toAccountId,
    String currency,
    long amount,
    TransferStatus status,
    Instant createdAt,
    Instant updatedAt
) {
}
