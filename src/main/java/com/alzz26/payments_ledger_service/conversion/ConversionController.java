package com.alzz26.payments_ledger_service.conversion;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

// REST endpoints for currency conversions, under /api/conversions
@RestController
@RequestMapping("/api/conversions")
public class ConversionController {
    private final ConversionService conversionService;

    // Receives ConversionService from Spring (constructor injection)
    public ConversionController(ConversionService conversionService) {
        this.conversionService = conversionService;
    }

    // POST /api/conversions  body: {"fromAccountId":7,"toAccountId":8,"amount":10000}
    // -> 201 Created + the conversion receipt; 400 / 404 / 422 via GlobalExceptionHandler
    @PostMapping
    public ResponseEntity<ConversionResponse> convert(@Valid @RequestBody ConversionRequest request) {
        ConversionResponse response = conversionService.convert(
            request.fromAccountId(),
            request.toAccountId(),
            request.amount()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
