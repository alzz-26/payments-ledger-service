package com.alzz26.payments_ledger_service.idempotency;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

// Database access for the idempotency_keys table
@Repository
public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {

    // Inserts the key if it's new. Returns 1 if inserted, 0 if it already exists
    @Modifying
    @Query(value = """
        INSERT INTO idempotency_keys (idempotency_key, request_hash)
        VALUES (:key, :hash)
        ON CONFLICT (idempotency_key) DO NOTHING
        """, nativeQuery = true)
    int insertIfNew(@Param("key") String key, @Param("hash") String hash);

    // Finds the row for a key
    Optional<IdempotencyKey> findByIdempotencyKey(String idempotencyKey);
}
