package com.example.assessment.dtos;
import com.example.assessment.enums.TransactionType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request to credit or debit a wallet
 */
public record TransactionRequest(
    @NotNull(message = "Wallet ID is required")
    UUID walletId,
    
    @NotNull(message = "Amount is required")
    @Min(value = 1, message = "Amount must be greater than zero")
    Long amount,
    
    @NotNull(message = "Transaction type is required")
    TransactionType type,
    
    @NotBlank(message = "Idempotency key is required")
    String idempotencyKey,
    
    String description
) {}