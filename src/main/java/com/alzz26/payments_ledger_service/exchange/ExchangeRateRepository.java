package com.alzz26.payments_ledger_service.exchange;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// Database access for ExchangeRate. Spring Data provides save, findById, findAll, etc.
@Repository
public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long>{

    // Finds the rate for one direction (base -> quote); empty if the pair doesn't exist
    Optional<ExchangeRate> findByBaseCurrencyAndQuoteCurrency(String baseCurrency, String quoteCurrency);
}
