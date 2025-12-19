package com.example.assessment.exceptions;

public class InvalidTransactionException extends WalletServiceException {
    public InvalidTransactionException(String message) {
        super(message);
    }
}