package com.alzz26.payments_ledger_service.transfer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TransferEventRepository extends JpaRepository<TransferEvent, Long>{
    
}
