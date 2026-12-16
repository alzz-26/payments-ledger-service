package com.alzz26.payments_ledger_service.transfer;

import java.time.Instant;

import com.alzz26.payments_ledger_service.ledger.LedgerTransaction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "transfer_events")
public class TransferEvent {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transfer_id", nullable = false)
    private Transfer transfer;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private LedgerTransaction transaction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = true)
    private TransferStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransferStatus toStatus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TransferEvent() {
        //For Jpa
    }

    public TransferEvent(
        Transfer transfer,
        LedgerTransaction transaction,
        TransferStatus fromStatus,
        TransferStatus toStatus
    ) {
        this.transfer = transfer;
        this.transaction = transaction;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.createdAt = Instant.now();
    }

    public Long getId() { return this.id; }
    public Transfer getTransfer() { return this.transfer; }
    public LedgerTransaction getTransaction() { return this.transaction; }
    public TransferStatus getFromStatus() { return this.fromStatus; }
    public TransferStatus getToStatus() { return this.toStatus; }
    public Instant getCreatedAt() { return this.createdAt; }
}
