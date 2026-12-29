package com.alzz26.payments_ledger_service.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import java.util.Optional;

// Database access for Account. Spring Data provides save, findById, findAll, etc.
@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    // Finds the account with the given type and currency (used to find the SYSTEM account)
    Optional<Account> findByTypeAndCurrency(AccountType type, String currency);

    // Finds an account and locks its row until the transaction ends
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);
}
