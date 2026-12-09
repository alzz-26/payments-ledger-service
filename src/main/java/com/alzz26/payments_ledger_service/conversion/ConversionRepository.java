package com.alzz26.payments_ledger_service.conversion;

import org.springframework.data.jpa.repository.JpaRepository;
// Database access for Conversion. Spring Data provides save, findById, findAll, etc.
public interface ConversionRepository extends JpaRepository<Conversion, Long> {
}
