package com.example.assessment.utils;


import com.example.assessment.dtos.TransactionResponse;
import com.example.assessment.dtos.WalletResponse;
import com.example.assessment.entities.Wallet;
import com.example.assessment.entities.WalletTransaction;
import org.springframework.stereotype.Component;

/**
 * Mapper class for converting between entities and DTOs
 */
@Component
public class WalletMapper {

    /**
     * Convert Wallet entity to WalletResponse DTO
     * @param wallet Wallet entity
     * @return WalletResponse DTO
     */
    public WalletResponse toWalletResponse(Wallet wallet) {
        if (wallet == null) {
            return null;
        }
        return new WalletResponse(
            wallet.getId(),
            wallet.getBalance(),
            wallet.getCreatedAt(),
            wallet.getUpdatedAt()
        );
    }

    /**
     * Convert WalletTransaction entity to TransactionResponse DTO
     * @param transaction WalletTransaction entity
     * @param message Custom message for the response
     * @return TransactionResponse DTO
     */
    public TransactionResponse toTransactionResponse(WalletTransaction transaction, String message) {
        if (transaction == null) {
            return null;
        }
        return new TransactionResponse(
            transaction.getId(),
            transaction.getWalletId(),
            transaction.getAmount(),
            transaction.getType(),
            transaction.getIdempotencyKey(),
            transaction.getCreatedAt(),
            message
        );
    }

    /**
     * Convert WalletTransaction entity to TransactionResponse DTO with default message
     * @param transaction WalletTransaction entity
     * @return TransactionResponse DTO
     */
    public TransactionResponse toTransactionResponse(WalletTransaction transaction) {
        return toTransactionResponse(transaction, "Transaction processed successfully");
    }
}