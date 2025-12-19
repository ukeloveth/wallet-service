package com.example.assessment.services.impl;

import com.example.assessment.dtos.*;
import com.example.assessment.entities.Wallet;
import com.example.assessment.entities.WalletTransaction;
import com.example.assessment.enums.TransactionType;
import com.example.assessment.exceptions.DuplicateTransactionException;
import com.example.assessment.exceptions.InsufficientBalanceException;
import com.example.assessment.exceptions.InvalidTransactionException;
import com.example.assessment.exceptions.WalletNotFoundException;
import com.example.assessment.repository.TransactionRepository;
import com.example.assessment.repository.WalletRepository;
import com.example.assessment.services.WalletService;
import com.example.assessment.utils.WalletMapper;
import com.example.assessment.utils.WalletUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Implementation of WalletService interface
 * Handles all wallet operations with ACID compliance
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WalletServiceImplementation implements WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final WalletMapper walletMapper;

    @Override
    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        log.info("Creating new wallet with initial balance: {}", request.initialBalance());

        Long initialBalance = request.initialBalance() != null ? request.initialBalance() : 0L;
        
        if (initialBalance < 0) {
            throw new InvalidTransactionException("Initial balance cannot be negative");
        }

        Wallet wallet = new Wallet(initialBalance);
        Wallet savedWallet = walletRepository.save(wallet);
        
        log.info("Wallet created successfully with ID: {}", savedWallet.getId());
        return walletMapper.toWalletResponse(savedWallet);
    }

    @Override
    @Transactional(readOnly = true)
    public Wallet getWallet(UUID walletId) {
        log.info("Fetching wallet with ID: {}", walletId);
        return walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId.toString()));
    }

    @Override
    @Transactional(readOnly = true)
    public WalletResponse getWalletResponse(UUID walletId) {
        Wallet wallet = getWallet(walletId);
        return walletMapper.toWalletResponse(wallet);
    }

    @Override
    @Transactional
    public TransactionResponse applyTransaction(TransactionRequest request) {
        log.info("Applying {} transaction for wallet: {}, amount: {}, idempotencyKey: {}", 
                request.type(), request.walletId(), request.amount(), request.idempotencyKey());

        // Check idempotency
        if (transactionRepository.existsByIdempotencyKey(request.idempotencyKey())) {
            log.warn("Duplicate transaction detected with idempotencyKey: {}", request.idempotencyKey());
            WalletTransaction existingTransaction = transactionRepository
                    .findByIdempotencyKey(request.idempotencyKey())
                    .orElseThrow(() -> new DuplicateTransactionException(request.idempotencyKey()));
            return walletMapper.toTransactionResponse(existingTransaction, 
                    "Transaction already processed (idempotent)");
        }

        // Validate amount
        WalletUtils.validatePositiveAmount(request.amount());

        // Validate transaction type
        if (request.type() != TransactionType.CREDIT && request.type() != TransactionType.DEBIT) {
            throw new InvalidTransactionException("Transaction type must be CREDIT or DEBIT");
        }

        // Lock and fetch wallet
        Wallet wallet = walletRepository.findByIdForUpdate(request.walletId())
                .orElseThrow(() -> new WalletNotFoundException(request.walletId().toString()));

        // Apply transaction based on type
        if (request.type() == TransactionType.DEBIT) {
            processDebit(wallet, request.amount());
        } else {
            processCredit(wallet, request.amount());
        }

        // Save wallet
        walletRepository.save(wallet);

        // Create transaction record
        WalletTransaction transaction = createTransactionRecord(
                wallet.getId(), 
                request.amount(), 
                request.type(), 
                request.idempotencyKey(),
                null,
                request.description()
        );

        log.info("Transaction applied successfully. Wallet ID: {}, New Balance: {}", 
                wallet.getId(), wallet.getBalance());

        return walletMapper.toTransactionResponse(transaction);
    }

    @Override
    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        log.info("Processing transfer from wallet: {} to wallet: {}, amount: {}, idempotencyKey: {}", 
                request.fromWalletId(), request.toWalletId(), request.amount(), request.idempotencyKey());

        // Check idempotency
        if (transactionRepository.existsByIdempotencyKey(request.idempotencyKey())) {
            log.warn("Duplicate transfer detected with idempotencyKey: {}", request.idempotencyKey());
            WalletTransaction existingTransaction = transactionRepository
                    .findByIdempotencyKey(request.idempotencyKey())
                    .orElseThrow(() -> new DuplicateTransactionException(request.idempotencyKey()));
            return walletMapper.toTransactionResponse(existingTransaction, 
                    "Transfer already processed (idempotent)");
        }

        // Validate amount
        WalletUtils.validatePositiveAmount(request.amount());

        // Validate sender and receiver are different
        if (request.fromWalletId().equals(request.toWalletId())) {
            throw new InvalidTransactionException("Cannot transfer to the same wallet");
        }

        // Lock and fetch both wallets (order by ID to prevent deadlock)
        UUID firstId = request.fromWalletId().compareTo(request.toWalletId()) < 0 
                ? request.fromWalletId() : request.toWalletId();
        UUID secondId = request.fromWalletId().equals(firstId) 
                ? request.toWalletId() : request.fromWalletId();

        Wallet firstWallet = walletRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new WalletNotFoundException(firstId.toString()));
        Wallet secondWallet = walletRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new WalletNotFoundException(secondId.toString()));

        // Identify sender and receiver
        Wallet sender = request.fromWalletId().equals(firstId) ? firstWallet : secondWallet;
        Wallet receiver = request.toWalletId().equals(firstId) ? firstWallet : secondWallet;

        // Perform atomic transfer
        processDebit(sender, request.amount());
        processCredit(receiver, request.amount());

        // Save both wallets
        walletRepository.save(sender);
        walletRepository.save(receiver);

        // Create transaction record for sender
        WalletTransaction transaction = createTransactionRecord(
                sender.getId(), 
                request.amount(), 
                TransactionType.TRANSFER, 
                request.idempotencyKey(),
                receiver.getId(),
                request.description() != null ? request.description() : 
                        String.format("Transfer to wallet %s", receiver.getId())
        );

        log.info("Transfer completed successfully. Sender balance: {}, Receiver balance: {}", 
                sender.getBalance(), receiver.getBalance());

        return walletMapper.toTransactionResponse(transaction, 
                "Transfer successful");
    }

    /**
     * Process debit operation
     */
    private void processDebit(Wallet wallet, Long amount) {
        if (!WalletUtils.hasSufficientBalance(wallet.getBalance(), amount)) {
            throw new InsufficientBalanceException(
                    wallet.getId().toString(), 
                    amount, 
                    wallet.getBalance()
            );
        }
        wallet.setBalance(wallet.getBalance() - amount);
    }

    /**
     * Process credit operation
     */
    private void processCredit(Wallet wallet, Long amount) {
        wallet.setBalance(wallet.getBalance() + amount);
    }

    /**
     * Create and save transaction record
     */
    private WalletTransaction createTransactionRecord(UUID walletId, Long amount, 
                                                     TransactionType type, String idempotencyKey,
                                                     UUID referenceWalletId, String description) {
        WalletTransaction transaction = new WalletTransaction(
                walletId,
                amount,
                type,
                idempotencyKey,
                referenceWalletId,
                description
        );
        return transactionRepository.save(transaction);
    }
}