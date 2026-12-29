package com.alzz26.payments_ledger_service.transfer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// Database access for the transfers table
@Repository
public interface TransferRepository extends JpaRepository<Transfer, Long>{
}
