package com.alzz26.payments_ledger_service.web;

import com.alzz26.payments_ledger_service.conversion.ConversionNotAllowedException;
import com.alzz26.payments_ledger_service.exchange.RateNotFoundException;
import com.alzz26.payments_ledger_service.idempotency.IdempotencyKeyReusedException;
import com.alzz26.payments_ledger_service.ledger.AccountMissingException;        // different package, so import
import com.alzz26.payments_ledger_service.ledger.FeeAccountMissingException;
import com.alzz26.payments_ledger_service.ledger.HoldAccountMissingException;
import com.alzz26.payments_ledger_service.ledger.InsufficientFundsException;
import com.alzz26.payments_ledger_service.ledger.SystemAccountMissingException;
import com.alzz26.payments_ledger_service.transfer.InvalidTransferStateException;
import com.alzz26.payments_ledger_service.transfer.TransferNotAllowedException;
import com.alzz26.payments_ledger_service.transfer.TransferNotFoundException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Converts exceptions thrown by any controller into RFC 9457 ProblemDetail responses
@RestControllerAdvice
public class GlobalExceptionHandler {

    // AccountMissingException -> 404 Not Found
    @ExceptionHandler(AccountMissingException.class)
    public ProblemDetail handleAccountMissing(AccountMissingException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // Missing SYSTEM, FEE or HOLD account -> 422 Unprocessable Content
    @ExceptionHandler({SystemAccountMissingException.class, FeeAccountMissingException.class, HoldAccountMissingException.class})
    public ProblemDetail handleInternalAccountMissing(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
    }

    // Conversion or transfer rule broken, not enough money, or an idempotency key reused -> 422 Unprocessable Content
    @ExceptionHandler({ConversionNotAllowedException.class, InsufficientFundsException.class, TransferNotAllowedException.class, IdempotencyKeyReusedException.class})
    public ProblemDetail handleRequestRejected(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
    }

    // InvalidTransferStateException -> 409 Conflict
    @ExceptionHandler(InvalidTransferStateException.class)
    public ProblemDetail handleInvalidTransferState(InvalidTransferStateException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    // Any DB constraint violation (e.g. duplicate owner + currency) -> 409 Conflict
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT, 
            "Request conflicts with a database constraint"
        );   // fixed message, not ex.getMessage()
    }

    // RateNotFoundException -> 404 Not Found
    @ExceptionHandler(RateNotFoundException.class)
    public ProblemDetail handleRateNotFound(RateNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // TransferNotFoundException -> 404 Not Found
    @ExceptionHandler(TransferNotFoundException.class)
    public ProblemDetail handleTransferNotFound(TransferNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }
}