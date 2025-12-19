package com.example.assessment.dtos;

import jakarta.validation.constraints.Min;

/**
 * Request to create a new wallet
 */
public record CreateWalletRequest(
    @Min(value = 0, message = "Initial balance cannot be negative")
    Long initialBalance
) {
    public CreateWalletRequest {
        if (initialBalance == null) {
            initialBalance = 0L;
        }
    }
}