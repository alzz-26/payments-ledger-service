package com.alzz26.payments_ledger_service.exchange;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

// Request body for PUT /api/admin/rates/{base}/{quote}, e.g. {"rate":88.5,"fee":200}
// rate: > 0, at most 11 digits before and 8 after the point; fee: >= 0, minor units of the base currency
public record RateRequest(
    @NotNull @Positive @Digits(integer = 11, fraction = 8) BigDecimal rate,
    @NotNull @PositiveOrZero Long fee) {
}
