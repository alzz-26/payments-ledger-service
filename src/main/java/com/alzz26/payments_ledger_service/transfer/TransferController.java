package com.alzz26.payments_ledger_service.transfer;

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

// REST endpoints for transfers, under /api/transfers
@RestController
@RequestMapping("/api/transfers")
public class TransferController {
    private final TransferService transferService;
    private final IdempotencyService idempotencyService;

    // Receives TransferService and IdempotencyService from Spring (constructor injection)
    public TransferController(TransferService transferService, IdempotencyService idempotencyService) {
        this.transferService = transferService;
        this.idempotencyService = idempotencyService;
    }

    // GET /api/transfers/{id} -> 200 OK + the transfer; 404 if missing
    @GetMapping("/{id}")
    public TransferResponse getTransfer(@PathVariable Long id) {
        return transferService.getTransfer(id);
    }

    // POST /api/transfers  header: Idempotency-Key  body: {"fromAccountId":14,"toAccountId":15,"amount":50000}
    // -> 201 Created + the PENDING transfer; a retry with the same key gets the same response
    @PostMapping
    public ResponseEntity<String> createTransfer(
        @RequestHeader("Idempotency-Key") String key,
        @Valid @RequestBody TransferRequest request
    ) {
        IdempotencyKey result = idempotencyService.execute(
            key,
            "create-transfer",
            request,
            HttpStatus.CREATED.value(),
            () -> transferService.createTransfer(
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

    // POST /api/transfers/{id}/complete -> 200 OK + the COMPLETED transfer; 404 / 409 / 422
    @PostMapping("/{id}/complete")
    public ResponseEntity<TransferResponse> completeTransfer(@PathVariable Long id) {
        TransferResponse response = transferService.completeTransfer(id);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    // POST /api/transfers/{id}/fail -> 200 OK + the FAILED transfer; 404 / 409 / 422
    @PostMapping("/{id}/fail")
    public ResponseEntity<TransferResponse> failTransfer(@PathVariable Long id) {
        TransferResponse response = transferService.failTransfer(id);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    // POST /api/transfers/{id}/reverse -> 200 OK + the REVERSED transfer; 404 / 409 / 422
    @PostMapping("/{id}/reverse")
    public ResponseEntity<TransferResponse> reverseTransfer(@PathVariable Long id) {
        TransferResponse response = transferService.reverseTransfer(id);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
