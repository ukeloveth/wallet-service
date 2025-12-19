package com.example.assessment.exceptions;

public class DuplicateTransactionException extends WalletServiceException {
    public DuplicateTransactionException(String idempotencyKey) {
        super(String.format("Transaction with idempotency key '%s' already exists", idempotencyKey));
    }
}