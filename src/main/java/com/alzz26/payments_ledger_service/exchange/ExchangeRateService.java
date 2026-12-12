package com.alzz26.payments_ledger_service.exchange;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Exchange rate operations: create or update a rate, get one pair, list all.
 * Called by ExchangeRateController and AdminRateController; uses ExchangeRateRepository.
 */
@Service
public class ExchangeRateService {
    private final ExchangeRateRepository exchangeRepo;

    // Receives the repository from Spring (constructor injection)
    public ExchangeRateService(ExchangeRateRepository exchangeRepo) {
        this.exchangeRepo = exchangeRepo;
    }

    // Sets the rate and fee for base -> quote: updates the existing pair, or creates it if missing
    @Transactional
    public RateResponse updateRate(String base, String quote, BigDecimal rate, Long fee) {
        Optional<ExchangeRate> existing = exchangeRepo.findByBaseCurrencyAndQuoteCurrency(base, quote);
        if (existing.isPresent()) {
            ExchangeRate exchangeRate = existing.get();
            exchangeRate.updateRate(rate, fee);   // saved automatically at commit (dirty checking)
            return toResponse(exchangeRate);
        }
        // Pair not found: insert a new row
        ExchangeRate created = exchangeRepo.save(new ExchangeRate(base, quote, rate, fee));
        return toResponse(created);
    }

    // Returns the rate for base -> quote; throws RateNotFoundException (404) if missing
    public RateResponse getRate(String base, String quote) {
        ExchangeRate rate = exchangeRepo
        .findByBaseCurrencyAndQuoteCurrency(base, quote)
        .orElseThrow(() -> new RateNotFoundException(base, quote));
        return toResponse(rate);
    }

    // Returns all stored rates
    public List<RateResponse> getAllRates() {
        List<ExchangeRate> allRates = exchangeRepo.findAll();
        List<RateResponse> rates = new ArrayList<>();
        for (ExchangeRate rate : allRates) {
            rates.add(toResponse(rate));
        }
        return rates;
    }

    // Converts an ExchangeRate entity into the API response record
    private RateResponse toResponse(ExchangeRate rate) {
        return new RateResponse(
            rate.getBaseCurrency(),
            rate.getQuoteCurrency(),
            rate.getRate(),
            rate.getFee(),
            rate.getUpdatedAt());
    }
}
