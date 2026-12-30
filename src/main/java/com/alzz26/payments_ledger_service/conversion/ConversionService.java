package com.alzz26.payments_ledger_service.conversion;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alzz26.payments_ledger_service.exchange.ExchangeRate;
import com.alzz26.payments_ledger_service.exchange.ExchangeRateRepository;
import com.alzz26.payments_ledger_service.exchange.RateNotFoundException;
import com.alzz26.payments_ledger_service.ledger.Account;
import com.alzz26.payments_ledger_service.ledger.AccountMissingException;
import com.alzz26.payments_ledger_service.ledger.AccountRepository;
import com.alzz26.payments_ledger_service.ledger.AccountType;
import com.alzz26.payments_ledger_service.ledger.FeeAccountMissingException;
import com.alzz26.payments_ledger_service.ledger.InsufficientFundsException;
import com.alzz26.payments_ledger_service.ledger.LedgerEntry;
import com.alzz26.payments_ledger_service.ledger.LedgerEntryRepository;
import com.alzz26.payments_ledger_service.ledger.LedgerTransaction;
import com.alzz26.payments_ledger_service.ledger.LedgerTransactionRepository;
import com.alzz26.payments_ledger_service.ledger.SystemAccountMissingException;
import com.alzz26.payments_ledger_service.ledger.TransactionType;

/**
 * Currency conversion between two accounts of the same owner.
 * Called by ConversionController; uses the ledger repositories, the exchange rate repository
 * and ConversionRepository.
 */
@Service
public class ConversionService {
    private final LedgerEntryRepository ledgerRepo;
    private final AccountRepository accountRepo;
    private final LedgerTransactionRepository transactionRepo;
    private final ConversionRepository conversionRepo;
    private final ExchangeRateRepository exchangeRepo;

    // Receives the repositories from Spring (constructor injection)
    public ConversionService(
        LedgerEntryRepository ledgerRepo,
        AccountRepository accountRepo,
        LedgerTransactionRepository transactionRepo,
        ConversionRepository conversionRepo,
        ExchangeRateRepository exchangeRepo
    ) {
        this.ledgerRepo = ledgerRepo;
        this.accountRepo = accountRepo;
        this.transactionRepo = transactionRepo;
        this.conversionRepo = conversionRepo;
        this.exchangeRepo = exchangeRepo;
    }

    // Converts sourceAmount (minor units, fee included) from one account to another account in a different currency.
    // targetAmount = (sourceAmount - fee) x rate, rounded DOWN to whole minor units.
    // Saves one CONVERSION transaction, four/five ledger entries and one conversions row, all in one database transaction.
    // Entries: source currency -> user -sourceAmount, FEE +fee, SYSTEM +(sourceAmount - fee)
    //          target currency -> SYSTEM -targetAmount, user +targetAmount
    @Transactional
    public ConversionResponse convert(Long fromAccountId, Long toAccountId, long sourceAmount) {
        // 1. Load both user accounts (404 if missing); the source account's row stays locked until the transaction ends
        Account fromUserAccount = accountRepo
            .findByIdForUpdate(fromAccountId)
            .orElseThrow(() -> new AccountMissingException(fromAccountId));
        Account toUserAccount = accountRepo
            .findById(toAccountId)
            .orElseThrow(() -> new AccountMissingException(toAccountId));

        String fromCurrency = fromUserAccount.getCurrency();
        String toCurrency = toUserAccount.getCurrency();

        // 2. Account checks (422)
        if (fromUserAccount.getType() != AccountType.USER || toUserAccount.getType() != AccountType.USER) {
            throw new ConversionNotAllowedException("Conversions are only allowed between USER accounts.");
        }
        if (!fromUserAccount.getOwner().equals(toUserAccount.getOwner())) {
            throw new ConversionNotAllowedException("Both accounts must belong to the same owner.");
        }
        if (fromCurrency.equals(toCurrency)) {
            throw new ConversionNotAllowedException("Both accounts have currency " + fromCurrency + "; nothing to convert.");
        }

        // 3. Load the rate and fee for the pair (404 if missing)
        ExchangeRate exchangeRate = exchangeRepo
            .findByBaseCurrencyAndQuoteCurrency(fromCurrency, toCurrency)
            .orElseThrow(() -> new RateNotFoundException(fromCurrency, toCurrency));
        BigDecimal rate = exchangeRate.getRate();
        long fee = exchangeRate.getFee();

        // 4. Amount must be larger than the fee (422)
        if (sourceAmount <= fee) {
            throw new ConversionNotAllowedException(
                "Amount " + sourceAmount + " must be greater than the fee " + fee + " " + fromCurrency + " minor units.");
        }

        // 5. Source account must hold at least sourceAmount (422)
        long balance = ledgerRepo.getBalanceOf(fromAccountId);
        if (balance < sourceAmount) {
            throw new InsufficientFundsException(fromAccountId, balance, sourceAmount);
        }

        // 6. Calculate the converted amount: (sourceAmount - fee) x rate, rounded DOWN (DECISIONS #7)
        long amountAfterFee = sourceAmount - fee;
        long targetAmount = BigDecimal.valueOf(amountAfterFee)
            .multiply(rate)
            .setScale(0, RoundingMode.DOWN)
            .longValueExact();
        if (targetAmount <= 0) {
            throw new ConversionNotAllowedException("Amount is too small to convert to " + toCurrency + ".");
        }

        // 7. Load the SYSTEM and FEE accounts (422 if missing)
        Account fromSystemAccount = accountRepo
            .findByTypeAndCurrency(AccountType.SYSTEM, fromCurrency)
            .orElseThrow(() -> new SystemAccountMissingException(fromCurrency));
        Account fromFeeAccount = accountRepo
            .findByTypeAndCurrency(AccountType.FEE, fromCurrency)
            .orElseThrow(() -> new FeeAccountMissingException(fromCurrency));
        Account toSystemAccount = accountRepo
            .findByTypeAndCurrency(AccountType.SYSTEM, toCurrency)
            .orElseThrow(() -> new SystemAccountMissingException(toCurrency));

        // 8. Save the transaction header
        LedgerTransaction transaction = transactionRepo.save(new LedgerTransaction(TransactionType.CONVERSION));

        // 9. Save the entries (five, or four when the fee is 0); each currency sums to 0
        ledgerRepo.save(new LedgerEntry(transaction, fromUserAccount, -sourceAmount));
        if (fee > 0) ledgerRepo.save(new LedgerEntry(transaction, fromFeeAccount, +fee));
        ledgerRepo.save(new LedgerEntry(transaction, fromSystemAccount, +amountAfterFee));
        ledgerRepo.save(new LedgerEntry(transaction, toSystemAccount, -targetAmount));
        ledgerRepo.save(new LedgerEntry(transaction, toUserAccount, +targetAmount));

        // 10. Save the conversions row with the rate and fee used
        Conversion conversion = conversionRepo.save(new Conversion(
            transaction,
            fromUserAccount,
            toUserAccount,
            fromCurrency,
            toCurrency,
            rate,
            fee,
            sourceAmount,
            targetAmount
        ));

        // 11. Return the receipt
        return new ConversionResponse(
            conversion.getId(),
            transaction.getId(),
            fromAccountId,
            toAccountId,
            fromCurrency,
            toCurrency,
            sourceAmount,
            fee,
            rate,
            targetAmount,
            conversion.getCreatedAt()
        );
    }
}
