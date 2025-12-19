package com.example.assessment.exceptions;

/**
 * Base exception for wallet service
 */
public class WalletServiceException extends RuntimeException {
    public WalletServiceException(String message) {
        super(message);
    }

    public WalletServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}