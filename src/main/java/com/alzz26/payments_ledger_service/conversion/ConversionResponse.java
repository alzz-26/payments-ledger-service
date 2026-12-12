package com.alzz26.payments_ledger_service.conversion;

import java.math.BigDecimal;
import java.time.Instant;

// Response body for POST /api/conversions: the receipt of one conversion
// Amounts and fee are in minor units; fee is in the source currency
public record ConversionResponse(
    Long conversionId,
    Long transactionId,
    Long fromAccountId,
    Long toAccountId,
    String fromCurrency,
    String toCurrency,
    Long sourceAmount,
    Long fee,
    BigDecimal rate,
    Long targetAmount,
    Instant createdAt
) {
}
