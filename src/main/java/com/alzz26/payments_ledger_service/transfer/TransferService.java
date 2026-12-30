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

// Business logic for transfers: create, read, complete, fail and reverse
@Service
public class TransferService {
    private final TransferRepository transferRepo;
    private final TransferEventRepository eventsRepo;
    private final AccountRepository accountRepo;
    private final LedgerEntryRepository ledgerRepo;
    private final LedgerTransactionRepository transactionRepo;

    // Receives the repositories from Spring (constructor injection)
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

    // Saves one ledger transaction, its two entries (debit -, credit +) and the event for the status change
    private void recordStep(Transfer transfer, Account debit, Account credit, TransferStatus fromStatus) {
        LedgerTransaction transaction = transactionRepo.save(new LedgerTransaction(TransactionType.TRANSFER));
        ledgerRepo.save(new LedgerEntry(transaction, debit, -transfer.getAmount()));
        ledgerRepo.save(new LedgerEntry(transaction, credit, +transfer.getAmount()));
        eventsRepo.save(new TransferEvent(transfer, transaction, fromStatus, transfer.getStatus()));
    }

    // Converts a Transfer entity to the API response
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

    // Returns one transfer by id, or throws TransferNotFoundException
    @Transactional(readOnly = true)
    public TransferResponse getTransfer(Long id) {
        Transfer transfer = transferRepo
            .findById(id)
            .orElseThrow(() -> new TransferNotFoundException(id));
        
        return toResponse(transfer);
    }

    // Creates a PENDING transfer and moves the amount from the sender to the HOLD account
    @Transactional
    public TransferResponse createTransfer(Long fromAccountId, Long toAccountId, long amount) {
        // 1. Load both accounts; the sender's row stays locked until the transaction ends
        Account fromUserAccount = accountRepo
            .findByIdForUpdate(fromAccountId)
            .orElseThrow(() -> new AccountMissingException(fromAccountId));
        Account toUserAccount = accountRepo
            .findById(toAccountId)
            .orElseThrow(() -> new AccountMissingException(toAccountId));
        
        String currency = fromUserAccount.getCurrency();
        
        // 2. Check the rules: different owners, both USER accounts, same currency
        if (fromUserAccount.getOwner().equals(toUserAccount.getOwner())) {
            throw new TransferNotAllowedException("Transfers cannot be carried out within same owner accounts.");
        }
        if (fromUserAccount.getType() != AccountType.USER || toUserAccount.getType() != AccountType.USER) {
            throw new TransferNotAllowedException("Transfers are only allowed between USER accounts.");
        }
        if (!fromUserAccount.getCurrency().equals(toUserAccount.getCurrency())) {
            throw new TransferNotAllowedException("Transfers are only allowed within same currency accounts.");
        }

        // 3. Check the sender has enough money
        long balance = ledgerRepo.getBalanceOf(fromAccountId);
        if (balance < amount) {
            throw new InsufficientFundsException(fromAccountId, balance, amount);
        }

        // 4. Load the HOLD account for the currency
        Account holdAccount = accountRepo
            .findByTypeAndCurrency(AccountType.HOLD, currency)
            .orElseThrow(() -> new HoldAccountMissingException(currency));
        
        // 5. Save the transfer (status PENDING)
        Transfer transfer = transferRepo.save(new Transfer(fromUserAccount, toUserAccount, currency, amount));

        // 6. Move the money sender -> HOLD; the first event has no previous status
        recordStep(transfer, fromUserAccount, holdAccount, null);

        return toResponse(transfer);
    }

    // Completes a PENDING transfer: moves the amount from HOLD to the receiver
    @Transactional
    public TransferResponse completeTransfer(Long transferId) {
        Transfer transfer = transferRepo
            .findByIdForUpdate(transferId)
            .orElseThrow(() -> new TransferNotFoundException(transferId));
        
        TransferStatus currStatus = transfer.getStatus();

        transfer.moveTo(TransferStatus.COMPLETED);

        Account holdAccount = accountRepo
            .findByTypeAndCurrency(AccountType.HOLD, transfer.getCurrency())
            .orElseThrow(() -> new HoldAccountMissingException(transfer.getCurrency()));

        recordStep(transfer, holdAccount, transfer.getToAccount(), currStatus);

        return toResponse(transfer);
    }

    // Fails a PENDING transfer: moves the amount from HOLD back to the sender
    @Transactional
    public TransferResponse failTransfer(Long transferId) {
        Transfer transfer = transferRepo
            .findByIdForUpdate(transferId)
            .orElseThrow(() -> new TransferNotFoundException(transferId));
        
        TransferStatus currStatus = transfer.getStatus();

        transfer.moveTo(TransferStatus.FAILED);

        Account holdAccount = accountRepo
            .findByTypeAndCurrency(AccountType.HOLD, transfer.getCurrency())
            .orElseThrow(() -> new HoldAccountMissingException(transfer.getCurrency()));

        recordStep(transfer, holdAccount, transfer.getFromAccount(), currStatus);

        return toResponse(transfer);
    }

    // Reverses a COMPLETED transfer: moves the amount from the receiver back to the sender
    @Transactional
    public TransferResponse reverseTransfer(Long transferId) {
        Transfer transfer = transferRepo
            .findByIdForUpdate(transferId)
            .orElseThrow(() -> new TransferNotFoundException(transferId));
        
        TransferStatus currStatus = transfer.getStatus();

        transfer.moveTo(TransferStatus.REVERSED);

        // Lock the receiver's account, then check it still has the money
        Long receiverId = transfer.getToAccount().getId();
        Account receiver = accountRepo
            .findByIdForUpdate(receiverId)
            .orElseThrow(() -> new AccountMissingException(receiverId));
        long balance = ledgerRepo.getBalanceOf(receiverId);
        if (balance < transfer.getAmount()) {
            throw new InsufficientFundsException(receiverId, balance, transfer.getAmount());
        }

        recordStep(transfer, receiver, transfer.getFromAccount(), currStatus);

        return toResponse(transfer);
    }
}
