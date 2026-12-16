package com.alzz26.payments_ledger_service.transfer;

import java.time.Instant;

import com.alzz26.payments_ledger_service.ledger.Account;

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
import jakarta.persistence.Table;

@Entity
@Table(name = "transfers")
public class Transfer {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_account_id", nullable = false)
    private Account fromAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_account_id", nullable = false)
    private Account toAccount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private Long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransferStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, updatable = true)
    private Instant updatedAt;

    protected Transfer() {
        //For Jpa
    }

    public Transfer(
        Account fromAccount,
        Account toAccount,
        String currency,
        Long amount
    ) {
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.currency = currency;
        this.amount = amount;
        this.status = TransferStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public Long getId() { return this.id; }
    public Account getFromAccount() { return this.fromAccount; }
    public Account getToAccount() { return this.toAccount; }
    public String getCurrency() { return this.currency; }
    public Long getAmount() { return this.amount; }
    public TransferStatus getStatus() { return this.status; }
    public Instant getCreatedAt() { return this.createdAt; }
    public Instant getUpdatedAt() { return this.updatedAt; }

    // Moves the transfer to the next status; throws if the move isn't allowed
    public void moveTo(TransferStatus next) {
        if (!status.canMoveTo(next)) {
            throw new InvalidTransferStateException(this.id, this.status, next);
        }
        this.status = next;
        this.updatedAt = Instant.now();
    }
}
