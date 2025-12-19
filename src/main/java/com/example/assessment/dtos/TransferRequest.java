package com.example.assessment.dtos;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request to transfer between wallets
 */
public record TransferRequest(
    @NotNull(message = "Sender wallet ID is required")
    UUID fromWalletId,
    
    @NotNull(message = "Receiver wallet ID is required")
    UUID toWalletId,
    
    @NotNull(message = "Amount is required")
    @Min(value = 1, message = "Amount must be greater than zero")
    Long amount,
    
    @NotBlank(message = "Idempotency key is required")
    String idempotencyKey,
    
    String description
) {}