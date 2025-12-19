package com.example.assessment.exceptions;

public class WalletNotFoundException extends WalletServiceException {
    public WalletNotFoundException(String walletId) {
        super(String.format("Wallet not found with ID: %s", walletId));
    }
}