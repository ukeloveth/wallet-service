package com.example.assessment.dtos;

import java.time.Instant;
import java.util.UUID;
/**
 * Response after creating a wallet
 */
public record WalletResponse(
    UUID walletId,
    Long balance,
    Instant createdAt,
    Instant updatedAt
) {}