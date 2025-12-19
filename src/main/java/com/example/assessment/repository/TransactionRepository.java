package com.example.assessment.repository;

import com.example.assessment.entities.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for WalletTransaction entity
 */
@Repository
public interface TransactionRepository extends JpaRepository<WalletTransaction, UUID> {

    /**
     * Check if a transaction with given idempotency key exists
     * @param idempotencyKey Unique idempotency key
     * @return true if exists, false otherwise
     */
    boolean existsByIdempotencyKey(String idempotencyKey);

    /**
     * Find transaction by idempotency key
     * @param idempotencyKey Unique idempotency key
     * @return Optional containing the transaction
     */
    Optional<WalletTransaction> findByIdempotencyKey(String idempotencyKey);
}