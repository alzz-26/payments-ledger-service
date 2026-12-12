package com.alzz26.payments_ledger_service.exchange;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only REST endpoints under /api/rates: list all exchange rates or get one pair.
 */
@RestController
@RequestMapping("/api/rates")
public class ExchangeRateController {
    private final ExchangeRateService exchangeService;

    // Receives ExchangeRateService from Spring (constructor injection)
    public ExchangeRateController(ExchangeRateService exchangeRateService) {
        this.exchangeService = exchangeRateService;
    }

    // GET /api/rates  -> 200 OK + all rates
    @GetMapping
    public ResponseEntity<List<RateResponse>> getAllRates() {
        List<RateResponse> allRates = exchangeService.getAllRates();
        return ResponseEntity.status(HttpStatus.OK).body(allRates);
    }

    // GET /api/rates/{base}/{quote}  -> 200 OK + the rate, or 404 if the pair doesn't exist
    @GetMapping("/{base}/{quote}")
    public ResponseEntity<RateResponse> getExchangeRate(@PathVariable String base, @PathVariable String quote) {
        RateResponse rate = exchangeService.getRate(base, quote);
        return ResponseEntity.status(HttpStatus.OK).body(rate);
    }
}
