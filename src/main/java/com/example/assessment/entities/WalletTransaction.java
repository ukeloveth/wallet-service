package com.example.assessment.entities;

import com.example.assessment.enums.TransactionType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Transaction entity for idempotency and audit trail
 */
@Entity
@Table(
    name = "transactions",
    uniqueConstraints = @UniqueConstraint(columnNames = "idempotency_key"),
    indexes = {
        @Index(name = "idx_wallet_id", columnList = "wallet_id"),
        @Index(name = "idx_idempotency_key", columnList = "idempotency_key")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(nullable = false)
    private Long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    @Column(name = "reference_wallet_id")
    private UUID referenceWalletId; // For transfers, stores the other wallet ID

    @Column(length = 500)
    private String description;

    @Column(name = "created_at",nullable = false, updatable = false)
    private Instant createdAt;

    public WalletTransaction(UUID walletId, Long amount, TransactionType type, 
                            String idempotencyKey, UUID referenceWalletId, String description) {
        this.walletId = walletId;
        this.amount = amount;
        this.type = type;
        this.idempotencyKey = idempotencyKey;
        this.referenceWalletId = referenceWalletId;
        this.description = description;
    }

    /**
     * Set timestamp before persisting
     */
    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}