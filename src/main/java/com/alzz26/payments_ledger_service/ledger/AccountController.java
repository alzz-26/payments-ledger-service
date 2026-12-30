package com.alzz26.payments_ledger_service.ledger;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alzz26.payments_ledger_service.idempotency.IdempotencyKey;
import com.alzz26.payments_ledger_service.idempotency.IdempotencyService;

import jakarta.validation.Valid;

/**
 * REST endpoints under /api/accounts: create an account, deposit money, get an account with its balance.
 * Each method passes the request to LedgerService and returns the result.
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final LedgerService ledgerService;
    private final IdempotencyService idempotencyService;

    // Receives LedgerService and IdempotencyService from Spring (constructor injection)
    public AccountController(LedgerService ledgerService, IdempotencyService idempotencyService) {
        this.ledgerService = ledgerService;
        this.idempotencyService = idempotencyService;
    }

    // POST /api/accounts  body: {"owner":"alice","currency":"INR"}  -> 201 Created + the new account
    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody AccountRequest request) {
        AccountResponse created = ledgerService.createAccount(request.owner(), request.currency());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // POST /api/accounts/{id}/deposits header: Idempotency-Key body: {"amount":50000}  -> 201 Created + the transaction id
    @PostMapping("/{id}/deposits")
    public ResponseEntity<String> deposit(
        @RequestHeader("Idempotency-Key") String key,
        @PathVariable Long id, 
        @Valid @RequestBody DepositRequest request
    ) {
        IdempotencyKey result = idempotencyService.execute(
            key,
            "create-deposit" + id,
            request,
            HttpStatus.CREATED.value(),
            () -> ledgerService.deposit(id, request.amount())
        );
        return ResponseEntity
            .status(result.getResponseStatus())
            .contentType(MediaType.APPLICATION_JSON)
            .body(result.getResponseBody());
    }

    // GET /api/accounts/{id}  -> 200 OK + the account with its balance
    @GetMapping("/{id}")
    public AccountResponse getAccount(@PathVariable Long id) {
        return ledgerService.getAccount(id);
    }
}
