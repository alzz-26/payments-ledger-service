package com.alzz26.payments_ledger_service.transfer;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Request body for POST /api/transfers; amount is in minor units
public record TransferRequest(
    @NotNull Long fromAccountId,
    @NotNull Long toAccountId,
    @NotNull @Positive Long amount
) {
}
