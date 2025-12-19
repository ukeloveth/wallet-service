package com.example.assessment.service_unit_test;

import com.example.assessment.dtos.*;
import com.example.assessment.entities.Wallet;
import com.example.assessment.entities.WalletTransaction;
import com.example.assessment.enums.TransactionType;
import com.example.assessment.exceptions.InsufficientBalanceException;
import com.example.assessment.exceptions.InvalidTransactionException;
import com.example.assessment.exceptions.WalletNotFoundException;
import com.example.assessment.repository.TransactionRepository;
import com.example.assessment.repository.WalletRepository;
import com.example.assessment.services.impl.WalletServiceImplementation;
import com.example.assessment.utils.WalletMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("WalletServiceImplementation Unit Tests")
class WalletServiceImplementationTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    private WalletMapper walletMapper = new WalletMapper();

    @InjectMocks
    private WalletServiceImplementation walletService;

    private UUID walletId1;
    private UUID walletId2;
    private Wallet wallet1;
    private Wallet wallet2;
    private String idempotencyKey;

    @BeforeEach
    void setUp() {
        walletService = new WalletServiceImplementation(
                walletRepository,
                transactionRepository,
                walletMapper
        );

        walletId1 = UUID.randomUUID();
        walletId2 = UUID.randomUUID();
        idempotencyKey = UUID.randomUUID().toString();

        wallet1 = new Wallet();
        wallet1.setId(walletId1);
        wallet1.setBalance(10000L);
        wallet1.setCreatedAt(Instant.now());
        wallet1.setUpdatedAt(Instant.now());

        wallet2 = new Wallet();
        wallet2.setId(walletId2);
        wallet2.setBalance(5000L);
        wallet2.setCreatedAt(Instant.now());
        wallet2.setUpdatedAt(Instant.now());
    }

    // ========== createWallet Tests ==========

    @Test
    @DisplayName("Should create wallet with initial balance")
    void createWallet_WithInitialBalance_ShouldCreateWallet() {
        Long initialBalance = 5000L;
        CreateWalletRequest request = new CreateWalletRequest(initialBalance);
        Wallet newWallet = new Wallet(initialBalance);
        newWallet.setId(walletId1);
        newWallet.setCreatedAt(Instant.now());
        newWallet.setUpdatedAt(Instant.now());

        when(walletRepository.save(any(Wallet.class))).thenReturn(newWallet);

        WalletResponse response = walletService.createWallet(request);

        assertNotNull(response);
        assertEquals(walletId1, response.walletId());
        assertEquals(5000L, response.balance());
        verify(walletRepository, times(1)).save(any(Wallet.class));
    }

    @Test
    @DisplayName("Should create wallet with null initial balance (defaults to 0)")
    void createWallet_WithNullBalance_ShouldCreateWalletWithZeroBalance() {
        CreateWalletRequest request = new CreateWalletRequest(null);
        Wallet newWallet = new Wallet(0L);
        newWallet.setId(walletId1);
        newWallet.setCreatedAt(Instant.now());
        newWallet.setUpdatedAt(Instant.now());

        when(walletRepository.save(any(Wallet.class))).thenReturn(newWallet);

        WalletResponse response = walletService.createWallet(request);

        assertNotNull(response);
        assertEquals(0L, response.balance());
        verify(walletRepository, times(1)).save(argThat(wallet -> wallet.getBalance() == 0L));
    }

    @Test
    @DisplayName("Should create wallet with zero initial balance")
    void createWallet_WithZeroBalance_ShouldCreateWallet() {
        CreateWalletRequest request = new CreateWalletRequest(0L);
        Wallet newWallet = new Wallet(0L);
        newWallet.setId(walletId1);
        newWallet.setCreatedAt(Instant.now());
        newWallet.setUpdatedAt(Instant.now());

        when(walletRepository.save(any(Wallet.class))).thenReturn(newWallet);

        WalletResponse response = walletService.createWallet(request);

        assertNotNull(response);
        assertEquals(0L, response.balance());
        verify(walletRepository, times(1)).save(any(Wallet.class));
    }

    @Test
    @DisplayName("Should throw exception when initial balance is negative")
    void createWallet_WithNegativeBalance_ShouldThrowException() {
        CreateWalletRequest request = new CreateWalletRequest(-1000L);

        InvalidTransactionException exception = assertThrows(
                InvalidTransactionException.class,
                () -> walletService.createWallet(request)
        );

        assertEquals("Initial balance cannot be negative", exception.getMessage());
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    // ========== getWallet Tests ==========

    @Test
    @DisplayName("Should return wallet when found")
    void getWallet_WhenExists_ShouldReturnWallet() {
        when(walletRepository.findById(walletId1)).thenReturn(Optional.of(wallet1));

        Wallet result = walletService.getWallet(walletId1);

        assertNotNull(result);
        assertEquals(walletId1, result.getId());
        assertEquals(10000L, result.getBalance());
        verify(walletRepository, times(1)).findById(walletId1);
    }

    @Test
    @DisplayName("Should throw exception when wallet not found")
    void getWallet_WhenNotExists_ShouldThrowException() {
        when(walletRepository.findById(walletId1)).thenReturn(Optional.empty());

        WalletNotFoundException exception = assertThrows(
                WalletNotFoundException.class,
                () -> walletService.getWallet(walletId1)
        );

        assertTrue(exception.getMessage().contains(walletId1.toString()));
        verify(walletRepository, times(1)).findById(walletId1);
    }

    // ========== getWalletResponse Tests ==========

    @Test
    @DisplayName("Should return wallet response when wallet exists")
    void getWalletResponse_WhenExists_ShouldReturnResponse() {
        when(walletRepository.findById(walletId1)).thenReturn(Optional.of(wallet1));

        WalletResponse response = walletService.getWalletResponse(walletId1);

        assertNotNull(response);
        assertEquals(walletId1, response.walletId());
        assertEquals(10000L, response.balance());
        verify(walletRepository, times(1)).findById(walletId1);
    }

    @Test
    @DisplayName("Should throw exception when wallet not found")
    void getWalletResponse_WhenNotExists_ShouldThrowException() {
        when(walletRepository.findById(walletId1)).thenReturn(Optional.empty());

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.getWalletResponse(walletId1)
        );
    }

    // ========== applyTransaction Tests ==========

    @Test
    @DisplayName("Should credit wallet successfully")
    void applyTransaction_Credit_ShouldIncreaseBalance() {
        Long creditAmount = 2000L;
        TransactionRequest request = new TransactionRequest(
                walletId1,
                creditAmount,
                TransactionType.CREDIT,
                idempotencyKey,
                "Test credit"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);
        when(walletRepository.findByIdForUpdate(walletId1)).thenReturn(Optional.of(wallet1));
        when(walletRepository.save(wallet1)).thenReturn(wallet1);

        WalletTransaction savedTransaction = new WalletTransaction(
                walletId1, creditAmount, TransactionType.CREDIT, idempotencyKey, null, "Test credit"
        );
        savedTransaction.setId(UUID.randomUUID());
        savedTransaction.setCreatedAt(Instant.now());
        when(transactionRepository.save(any(WalletTransaction.class))).thenReturn(savedTransaction);

        TransactionResponse response = walletService.applyTransaction(request);

        assertNotNull(response);
        assertEquals(12000L, wallet1.getBalance()); // 10000 + 2000
        assertEquals(TransactionType.CREDIT, response.type());
        assertEquals(creditAmount, response.amount());
        verify(walletRepository, times(1)).findByIdForUpdate(walletId1);
        verify(walletRepository, times(1)).save(wallet1);
        verify(transactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("Should debit wallet successfully when balance is sufficient")
    void applyTransaction_Debit_WithSufficientBalance_ShouldDecreaseBalance() {
        Long debitAmount = 3000L;
        TransactionRequest request = new TransactionRequest(
                walletId1,
                debitAmount,
                TransactionType.DEBIT,
                idempotencyKey,
                "Test debit"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);
        when(walletRepository.findByIdForUpdate(walletId1)).thenReturn(Optional.of(wallet1));
        when(walletRepository.save(wallet1)).thenReturn(wallet1);

        WalletTransaction savedTransaction = new WalletTransaction(
                walletId1, debitAmount, TransactionType.DEBIT, idempotencyKey, null, "Test debit"
        );
        savedTransaction.setId(UUID.randomUUID());
        savedTransaction.setCreatedAt(Instant.now());
        when(transactionRepository.save(any(WalletTransaction.class))).thenReturn(savedTransaction);

        TransactionResponse response = walletService.applyTransaction(request);

        assertNotNull(response);
        assertEquals(7000L, wallet1.getBalance()); // 10000 - 3000
        assertEquals(TransactionType.DEBIT, response.type());
        verify(walletRepository, times(1)).findByIdForUpdate(walletId1);
        verify(walletRepository, times(1)).save(wallet1);
    }

    @Test
    @DisplayName("Should throw exception when debit amount exceeds balance")
    void applyTransaction_Debit_WithInsufficientBalance_ShouldThrowException() {
        Long debitAmount = 15000L;
        TransactionRequest request = new TransactionRequest(
                walletId1,
                debitAmount,
                TransactionType.DEBIT,
                idempotencyKey,
                "Test debit"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);
        when(walletRepository.findByIdForUpdate(walletId1)).thenReturn(Optional.of(wallet1));

        InsufficientBalanceException exception = assertThrows(
                InsufficientBalanceException.class,
                () -> walletService.applyTransaction(request)
        );

        assertTrue(exception.getMessage().contains(walletId1.toString()));
        assertEquals(10000L, wallet1.getBalance()); // Balance unchanged
        verify(walletRepository, never()).save(any(Wallet.class));
        verify(transactionRepository, never()).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("Should return existing transaction when idempotency key is duplicate")
    void applyTransaction_WithDuplicateIdempotencyKey_ShouldReturnExistingTransaction() {
        TransactionRequest request = new TransactionRequest(
                walletId1,
                2000L,
                TransactionType.CREDIT,
                idempotencyKey,
                "Test credit"
        );

        WalletTransaction existingTransaction = new WalletTransaction(
                walletId1, 2000L, TransactionType.CREDIT, idempotencyKey, null, "Test credit"
        );
        existingTransaction.setId(UUID.randomUUID());
        existingTransaction.setCreatedAt(Instant.now());

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(true);
        when(transactionRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingTransaction));

        TransactionResponse response = walletService.applyTransaction(request);

        assertNotNull(response);
        assertEquals("Transaction already processed (idempotent)", response.message());
        verify(transactionRepository, times(1)).existsByIdempotencyKey(idempotencyKey);
        verify(walletRepository, never()).findByIdForUpdate(any(UUID.class));
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    @DisplayName("Should throw exception when transaction type is invalid")
    void applyTransaction_WithInvalidType_ShouldThrowException() {
        TransactionRequest request = new TransactionRequest(
                walletId1,
                2000L,
                TransactionType.TRANSFER,
                idempotencyKey,
                "Test"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);

        InvalidTransactionException exception = assertThrows(
                InvalidTransactionException.class,
                () -> walletService.applyTransaction(request)
        );

        assertEquals("Transaction type must be CREDIT or DEBIT", exception.getMessage());
        verify(walletRepository, never()).findByIdForUpdate(any(UUID.class));
    }

    @Test
    @DisplayName("Should throw exception when wallet not found")
    void applyTransaction_WhenWalletNotFound_ShouldThrowException() {
        TransactionRequest request = new TransactionRequest(
                walletId1,
                2000L,
                TransactionType.CREDIT,
                idempotencyKey,
                "Test credit"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);
        when(walletRepository.findByIdForUpdate(walletId1)).thenReturn(Optional.empty());

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.applyTransaction(request)
        );
    }

    // ========== transfer Tests ==========

    @Test
    @DisplayName("Should transfer money between wallets successfully")
    void transfer_WithValidWallets_ShouldTransferSuccessfully() {
        Long transferAmount = 2000L;
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                transferAmount,
                idempotencyKey,
                "Test transfer"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);
        when(walletRepository.findByIdForUpdate(walletId1)).thenReturn(Optional.of(wallet1));
        when(walletRepository.findByIdForUpdate(walletId2)).thenReturn(Optional.of(wallet2));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WalletTransaction savedTransaction = new WalletTransaction(
                walletId1, transferAmount, TransactionType.TRANSFER, idempotencyKey, walletId2, "Test transfer"
        );
        savedTransaction.setId(UUID.randomUUID());
        savedTransaction.setCreatedAt(Instant.now());
        when(transactionRepository.save(any(WalletTransaction.class))).thenReturn(savedTransaction);

        TransactionResponse response = walletService.transfer(request);

        assertNotNull(response);
        assertEquals(8000L, wallet1.getBalance()); // 10000 - 2000
        assertEquals(7000L, wallet2.getBalance()); // 5000 + 2000
        assertTrue(response.message().contains("Transfer successful"));
        verify(walletRepository, times(2)).save(any(Wallet.class));
        verify(transactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("Should throw exception when transferring to same wallet")
    void transfer_ToSameWallet_ShouldThrowException() {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId1,
                2000L,
                idempotencyKey,
                "Test transfer"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);

        InvalidTransactionException exception = assertThrows(
                InvalidTransactionException.class,
                () -> walletService.transfer(request)
        );

        assertEquals("Cannot transfer to the same wallet", exception.getMessage());
        verify(walletRepository, never()).findByIdForUpdate(any(UUID.class));
    }

    @Test
    @DisplayName("Should throw exception when sender has insufficient balance")
    void transfer_WithInsufficientBalance_ShouldThrowException() {
        Long transferAmount = 15000L;
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                transferAmount,
                idempotencyKey,
                "Test transfer"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);
        when(walletRepository.findByIdForUpdate(walletId1)).thenReturn(Optional.of(wallet1));
        when(walletRepository.findByIdForUpdate(walletId2)).thenReturn(Optional.of(wallet2));

        InsufficientBalanceException exception = assertThrows(
                InsufficientBalanceException.class,
                () -> walletService.transfer(request)
        );

        assertTrue(exception.getMessage().contains(walletId1.toString()));
        assertEquals(10000L, wallet1.getBalance()); // Unchanged
        assertEquals(5000L, wallet2.getBalance()); // Unchanged
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    @DisplayName("Should return existing transaction when idempotency key is duplicate")
    void transfer_WithDuplicateIdempotencyKey_ShouldReturnExistingTransaction() {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                2000L,
                idempotencyKey,
                "Test transfer"
        );

        WalletTransaction existingTransaction = new WalletTransaction(
                walletId1, 2000L, TransactionType.TRANSFER, idempotencyKey, walletId2, "Test transfer"
        );
        existingTransaction.setId(UUID.randomUUID());
        existingTransaction.setCreatedAt(Instant.now());

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(true);
        when(transactionRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(existingTransaction));

        TransactionResponse response = walletService.transfer(request);

        assertNotNull(response);
        assertEquals("Transfer already processed (idempotent)", response.message());
        verify(transactionRepository, times(1)).existsByIdempotencyKey(idempotencyKey);
        verify(walletRepository, never()).findByIdForUpdate(any(UUID.class));
    }


    @Test
    @DisplayName("Should throw exception when receiver wallet not found")
    void transfer_WhenReceiverNotFound_ShouldThrowException() {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                2000L,
                idempotencyKey,
                "Test transfer"
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);

        UUID firstId = walletId1.compareTo(walletId2) < 0 ? walletId1 : walletId2;
        UUID secondId = walletId1.equals(firstId) ? walletId2 : walletId1;

        if (firstId.equals(walletId1)) {
            when(walletRepository.findByIdForUpdate(walletId1)).thenReturn(Optional.of(wallet1));
            when(walletRepository.findByIdForUpdate(walletId2)).thenReturn(Optional.empty());
        } else {
            when(walletRepository.findByIdForUpdate(walletId2)).thenReturn(Optional.empty());
        }

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.transfer(request)
        );
    }

    @Test
    @DisplayName("Should use default description when description is null")
    void transfer_WithNullDescription_ShouldUseDefaultDescription() {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                2000L,
                idempotencyKey,
                null
        );

        when(transactionRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);
        when(walletRepository.findByIdForUpdate(walletId1)).thenReturn(Optional.of(wallet1));
        when(walletRepository.findByIdForUpdate(walletId2)).thenReturn(Optional.of(wallet2));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WalletTransaction savedTransaction = new WalletTransaction(
                walletId1, 2000L, TransactionType.TRANSFER, idempotencyKey, walletId2, null
        );
        savedTransaction.setId(UUID.randomUUID());
        savedTransaction.setCreatedAt(Instant.now());
        when(transactionRepository.save(any(WalletTransaction.class))).thenReturn(savedTransaction);

        walletService.transfer(request);

        verify(transactionRepository).save(argThat(transaction ->
                transaction.getDescription() != null &&
                        transaction.getDescription().contains("Transfer to wallet")
        ));
    }
}