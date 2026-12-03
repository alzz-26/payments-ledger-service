package com.alzz26.payments_ledger_service.exchange;

import java.math.BigDecimal;
import java.time.Instant;

// Response body for the rate endpoints; fee is in minor units of the base currency
public record RateResponse(String base, String quote, BigDecimal rate, Long fee, Instant updatedAt) {
}
