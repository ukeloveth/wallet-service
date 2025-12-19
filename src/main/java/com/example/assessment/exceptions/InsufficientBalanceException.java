package com.example.assessment.exceptions;

public class InsufficientBalanceException extends WalletServiceException {
    public InsufficientBalanceException(String walletId, Long required, Long available) {
        super(String.format("Insufficient balance in wallet %s. Required: %d, Available: %d", 
            walletId, required, available));
    }
}