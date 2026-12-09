package com.alzz26.payments_ledger_service.conversion;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Request body for POST /api/conversions, e.g. {"fromAccountId":7,"toAccountId":8,"amount":10000}
// amount: minor units of the source account's currency, fee included
public record ConversionRequest(
    @NotNull Long fromAccountId,
    @NotNull Long toAccountId,
    @NotNull @Positive Long amount
) {
}
