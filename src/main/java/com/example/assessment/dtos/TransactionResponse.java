package com.example.assessment.dtos;

import com.example.assessment.enums.TransactionType;

import java.time.Instant;
import java.util.UUID;

/**
 * Response after a transaction or transfer
 */
public record TransactionResponse(
    UUID transactionId,
    UUID walletId,
    Long amount,
    TransactionType type,
    String idempotencyKey,
    Instant createdAt,
    String message
) {}