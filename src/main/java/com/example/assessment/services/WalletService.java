package com.example.assessment.services;

import com.example.assessment.dtos.*;
import com.example.assessment.entities.Wallet;

import java.util.UUID;

/**
 * Service interface for wallet operations
 */
public interface WalletService {

    /**
     * Create a new wallet with optional initial balance
     * @param request Create wallet request
     * @return WalletResponse containing wallet details
     */
    WalletResponse createWallet(CreateWalletRequest request);

    /**
     * Get wallet details by ID
     * @param walletId Wallet UUID
     * @return Wallet entity
     */
    Wallet getWallet(UUID walletId);

    /**
     * Get wallet response by ID
     * @param walletId Wallet UUID
     * @return WalletResponse DTO
     */
    WalletResponse getWalletResponse(UUID walletId);

    /**
     * Apply a credit or debit transaction to a wallet
     * @param request Transaction request
     * @return TransactionResponse
     */
    TransactionResponse applyTransaction(TransactionRequest request);

    /**
     * Transfer money between two wallets atomically
     * @param request Transfer request
     * @return TransactionResponse
     */
    TransactionResponse transfer(TransferRequest request);
}