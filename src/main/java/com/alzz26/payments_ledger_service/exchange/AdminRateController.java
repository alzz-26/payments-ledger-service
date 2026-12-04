package com.alzz26.payments_ledger_service.exchange;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/**
 * Admin REST endpoints under /api/admin: create or update exchange rates.
 * Not protected by authentication (out of scope for this project).
 */
@RestController
@RequestMapping("/api/admin")
public class AdminRateController {
    private final ExchangeRateService exchangeService;

    // Receives ExchangeRateService from Spring (constructor injection)
    public AdminRateController(ExchangeRateService exchangeRateService) {
        this.exchangeService = exchangeRateService;
    }

    // PUT /api/admin/rates/{base}/{quote}  body: {"rate":88.5,"fee":200}
    // -> 200 OK + the stored rate; creates the pair if missing, otherwise updates it
    // Path currencies must be 3 capital letters, otherwise 400
    @PutMapping("/rates/{base}/{quote}")
    public ResponseEntity<RateResponse> updateRate(
        @PathVariable @Pattern(regexp = "^[A-Z]{3}$") String base,
        @PathVariable @Pattern(regexp = "^[A-Z]{3}$") String quote,
        @Valid @RequestBody RateRequest newRateRequest) {
        RateResponse newRate = exchangeService.updateRate(base, quote, newRateRequest.rate(), newRateRequest.fee());
        return ResponseEntity.status(HttpStatus.OK).body(newRate);
    }
}
