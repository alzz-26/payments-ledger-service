package com.alzz26.payments_ledger_service.idempotency;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "idempotency_keys")
public class IdempotencyKey {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, length = 100)
    private String idempotencyKey;

    @Column(nullable = false, updatable = false, length = 64)
    private String requestHash;

    @Column                      // empty until the response is saved
    private Integer responseStatus; // int or Integer?

    @Column
    private String responseBody;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected IdempotencyKey() {
    }

    // Saves the response that was sent for this key
    public void saveResponse(int status, String body) {
        this.responseStatus = status;
        this.responseBody = body;
    }

    public Long getId() { return this.id; }
    public String getIdempotencyKey() { return this.idempotencyKey; }
    public String getRequestHash() { return this.requestHash; }
    public Integer getResponseStatus() { return this.responseStatus; }
    public String getResponseBody() { return this.responseBody; }
    public Instant getCreatedAt() { return this.createdAt; }
}
