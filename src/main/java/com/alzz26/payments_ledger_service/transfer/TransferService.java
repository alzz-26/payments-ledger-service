package com.alzz26.payments_ledger_service.transfer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alzz26.payments_ledger_service.ledger.Account;
import com.alzz26.payments_ledger_service.ledger.AccountMissingException;
import com.alzz26.payments_ledger_service.ledger.AccountRepository;
import com.alzz26.payments_ledger_service.ledger.AccountType;
import com.alzz26.payments_ledger_service.ledger.HoldAccountMissingException;
import com.alzz26.payments_ledger_service.ledger.InsufficientFundsException;
import com.alzz26.payments_ledger_service.ledger.LedgerEntry;
import com.alzz26.payments_ledger_service.ledger.LedgerEntryRepository;
import com.alzz26.payments_ledger_service.ledger.LedgerTransaction;
import com.alzz26.payments_ledger_service.ledger.LedgerTransactionRepository;
import com.alzz26.payments_ledger_service.ledger.TransactionType;

@Service
public class TransferService {
    private final TransferRepository transferRepo;
    private final TransferEventRepository eventsRepo;
    private final AccountRepository accountRepo;
    private final LedgerEntryRepository ledgerRepo;
    private final LedgerTransactionRepository transactionRepo;

    public TransferService(
        TransferRepository transferRepo,
        TransferEventRepository eventsRepo,
        AccountRepository accountRepo,
        LedgerEntryRepository ledgerRepo,
        LedgerTransactionRepository transactionRepo
    ) {
        this.transferRepo = transferRepo;
        this.eventsRepo = eventsRepo;
        this.accountRepo = accountRepo;
        this.ledgerRepo = ledgerRepo;
        this.transactionRepo = transactionRepo;
    }

    private TransferResponse toResponse(Transfer transfer) {
        return new TransferResponse(
            transfer.getId(),
            transfer.getFromAccount().getId(),
            transfer.getToAccount().getId(),
            transfer.getCurrency(),
            transfer.getAmount(),
            transfer.getStatus(),
            transfer.getCreatedAt(),
            transfer.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransfer(Long id) {
        Transfer transfer = transferRepo
            .findById(id)
            .orElseThrow(() -> new TransferNotFoundException(id));
        
        return toResponse(transfer);
    }

    @Transactional
    public TransferResponse createTransfer(Long fromAccountId, Long toAccountId, long amount) {
        Account fromUserAccount = accountRepo
            .findById(fromAccountId)
            .orElseThrow(() -> new AccountMissingException(fromAccountId));
        Account toUserAccount = accountRepo
            .findById(toAccountId)
            .orElseThrow(() -> new AccountMissingException(toAccountId));
        
        String currency = fromUserAccount.getCurrency();
        
        if (fromUserAccount.getOwner().equals(toUserAccount.getOwner())) {
            throw new TransferNotAllowedException("Transfers cannot be carried out within same owner accounts.");
        }
        if (fromUserAccount.getType() != AccountType.USER || toUserAccount.getType() != AccountType.USER) {
            throw new TransferNotAllowedException("Transfers are only allowed between USER accounts.");
        }
        if (!fromUserAccount.getCurrency().equals(toUserAccount.getCurrency())) {
            throw new TransferNotAllowedException("Transfers are only allowed within same currency accounts.");
        }

        long balance = ledgerRepo.getBalanceOf(fromAccountId);
        if (balance < amount) {
            throw new InsufficientFundsException(fromAccountId, balance, amount);
        }

        Account holdAccount = accountRepo
            .findByTypeAndCurrency(AccountType.HOLD, currency)
            .orElseThrow(() -> new HoldAccountMissingException(currency));
        
        Transfer transfer = transferRepo.save(new Transfer(fromUserAccount, toUserAccount, currency, amount));

        LedgerTransaction transaction = transactionRepo.save(new LedgerTransaction(TransactionType.TRANSFER));

        ledgerRepo.save(new LedgerEntry(transaction, fromUserAccount, -amount));
        ledgerRepo.save(new LedgerEntry(transaction, holdAccount, +amount));

        eventsRepo.save(new TransferEvent(transfer, transaction, null, TransferStatus.PENDING));

        return toResponse(transfer);
    }
}
