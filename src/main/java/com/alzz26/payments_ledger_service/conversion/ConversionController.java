package com.alzz26.payments_ledger_service.conversion;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alzz26.payments_ledger_service.idempotency.IdempotencyKey;
import com.alzz26.payments_ledger_service.idempotency.IdempotencyService;

import jakarta.validation.Valid;

// REST endpoints for currency conversions, under /api/conversions
@RestController
@RequestMapping("/api/conversions")
public class ConversionController {
    private final ConversionService conversionService;
    private final IdempotencyService idempotencyService;

    // Receives ConversionService and IdempotencyService from Spring (constructor injection)
    public ConversionController(ConversionService conversionService, IdempotencyService idempotencyService) {
        this.conversionService = conversionService;
        this.idempotencyService = idempotencyService;
    }

    // POST /api/conversions header: Idempotency-Key body: {"fromAccountId":7,"toAccountId":8,"amount":10000}
    // -> 201 Created + the conversion receipt; 400 / 404 / 422 via GlobalExceptionHandler
    @PostMapping
    public ResponseEntity<String> convert(
        @RequestHeader("Idempotency-Key") String key,
        @Valid @RequestBody ConversionRequest request
    ) {
        IdempotencyKey result = idempotencyService.execute(
            key,
            "create-conversion",
            request,
            HttpStatus.CREATED.value(),
            () -> conversionService.convert(
                request.fromAccountId(),
                request.toAccountId(),
                request.amount()
            )
        );
        return ResponseEntity
            .status(result.getResponseStatus())
            .contentType(MediaType.APPLICATION_JSON)
            .body(result.getResponseBody());
    }
}
