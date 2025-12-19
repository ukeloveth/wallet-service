package com.example.assessment.controller_integration_test;

import com.example.assessment.dtos.TransactionRequest;
import com.example.assessment.dtos.TransferRequest;
import com.example.assessment.entities.Wallet;
import com.example.assessment.enums.TransactionType;
import com.example.assessment.repository.TransactionRepository;
import com.example.assessment.repository.WalletRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("TransactionController Integration Tests")
class TransactionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private UUID walletId1;
    private UUID walletId2;
    private String idempotencyKey1;
    private String idempotencyKey2;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        walletRepository.deleteAll();

        Wallet wallet1 = new Wallet(10000L);
        wallet1 = walletRepository.save(wallet1);
        walletId1 = wallet1.getId();

        Wallet wallet2 = new Wallet(5000L);
        wallet2 = walletRepository.save(wallet2);
        walletId2 = wallet2.getId();

        idempotencyKey1 = UUID.randomUUID().toString();
        idempotencyKey2 = UUID.randomUUID().toString();
    }

    // ========== POST /transactions Tests ==========

    @Test
    @DisplayName("Should credit wallet successfully")
    void applyTransaction_Credit_ShouldSucceed() throws Exception {
        TransactionRequest request = new TransactionRequest(
                walletId1,
                2000L,
                TransactionType.CREDIT,
                idempotencyKey1,
                "Test credit"
        );

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId1.toString()))
                .andExpect(jsonPath("$.amount").value(2000L))
                .andExpect(jsonPath("$.type").value("CREDIT"))
                .andExpect(jsonPath("$.idempotencyKey").value(idempotencyKey1))
                .andExpect(jsonPath("$.message").value("Transaction processed successfully"))
                .andExpect(jsonPath("$.transactionId").exists())
                .andExpect(jsonPath("$.createdAt").exists());

        Wallet wallet = walletRepository.findById(walletId1).orElseThrow();
        assertEquals(12000L, wallet.getBalance());
    }

    @Test
    @DisplayName("Should debit wallet successfully when balance is sufficient")
    void applyTransaction_Debit_WithSufficientBalance_ShouldSucceed() throws Exception {
        TransactionRequest request = new TransactionRequest(
                walletId1,
                3000L,
                TransactionType.DEBIT,
                idempotencyKey1,
                "Test debit"
        );

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("DEBIT"))
                .andExpect(jsonPath("$.amount").value(3000L));

        Wallet wallet = walletRepository.findById(walletId1).orElseThrow();
        assertEquals(7000L, wallet.getBalance());
    }

    @Test
    @DisplayName("Should return 400 when debit amount exceeds balance")
    void applyTransaction_Debit_WithInsufficientBalance_ShouldReturn400() throws Exception {
        TransactionRequest request = new TransactionRequest(
                walletId1,
                15000L,
                TransactionType.DEBIT,
                idempotencyKey1,
                "Test debit"
        );

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Insufficient balance")));

        Wallet wallet = walletRepository.findById(walletId1).orElseThrow();
        assertEquals(10000L, wallet.getBalance());
    }



    @Test
    @DisplayName("Should return 404 when wallet not found")
    void applyTransaction_WhenWalletNotFound_ShouldReturn404() throws Exception {
        UUID nonExistentWalletId = UUID.randomUUID();
        TransactionRequest request = new TransactionRequest(
                nonExistentWalletId,
                2000L,
                TransactionType.CREDIT,
                idempotencyKey1,
                "Test"
        );

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("not found")));
    }

    @Test
    @DisplayName("Should return 400 when validation fails - missing walletId")
    void applyTransaction_WithMissingWalletId_ShouldReturn400() throws Exception {
        String invalidJson = """
                {
                    "amount": 2000,
                    "type": "CREDIT",
                    "idempotencyKey": "%s",
                    "description": "Test"
                }
                """.formatted(idempotencyKey1);

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").exists());
    }

    @Test
    @DisplayName("Should return 400 when validation fails - negative amount")
    void applyTransaction_WithNegativeAmount_ShouldReturn400() throws Exception {
        TransactionRequest request = new TransactionRequest(
                walletId1,
                -1000L,
                TransactionType.CREDIT,
                idempotencyKey1,
                "Test"
        );

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").exists());
    }

    @Test
    @DisplayName("Should return 400 when validation fails - missing idempotency key")
    void applyTransaction_WithMissingIdempotencyKey_ShouldReturn400() throws Exception {
        String invalidJson = """
                {
                    "walletId": "%s",
                    "amount": 2000,
                    "type": "CREDIT",
                    "description": "Test"
                }
                """.formatted(walletId1);

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").exists());
    }

    // ========== POST /transfers Tests ==========

    @Test
    @DisplayName("Should transfer money between wallets successfully")
    void transfer_WithValidWallets_ShouldSucceed() throws Exception {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                2000L,
                idempotencyKey1,
                "Test transfer"
        );

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId1.toString()))
                .andExpect(jsonPath("$.amount").value(2000L))
                .andExpect(jsonPath("$.type").value("TRANSFER"))
                .andExpect(jsonPath("$.idempotencyKey").value(idempotencyKey1))
                .andExpect(jsonPath("$.message").value("Transfer successful"))
                .andExpect(jsonPath("$.transactionId").exists())
                .andExpect(jsonPath("$.createdAt").exists());

        Wallet sender = walletRepository.findById(walletId1).orElseThrow();
        Wallet receiver = walletRepository.findById(walletId2).orElseThrow();
        assertEquals(8000L, sender.getBalance());
        assertEquals(7000L, receiver.getBalance());
    }

    @Test
    @DisplayName("Should return 400 when transferring to same wallet")
    void transfer_ToSameWallet_ShouldReturn400() throws Exception {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId1,
                2000L,
                idempotencyKey1,
                "Test transfer"
        );

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("same wallet")));

        Wallet wallet = walletRepository.findById(walletId1).orElseThrow();
        assertEquals(10000L, wallet.getBalance());
    }

    @Test
    @DisplayName("Should return 400 when sender has insufficient balance")
    void transfer_WithInsufficientBalance_ShouldReturn400() throws Exception {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                15000L,
                idempotencyKey1,
                "Test transfer"
        );

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Insufficient balance")));

        Wallet sender = walletRepository.findById(walletId1).orElseThrow();
        Wallet receiver = walletRepository.findById(walletId2).orElseThrow();
        assertEquals(10000L, sender.getBalance());
        assertEquals(5000L, receiver.getBalance());
    }


    @Test
    @DisplayName("Should return 404 when sender wallet not found")
    void transfer_WhenSenderNotFound_ShouldReturn404() throws Exception {
        UUID nonExistentWalletId = UUID.randomUUID();
        TransferRequest request = new TransferRequest(
                nonExistentWalletId,
                walletId2,
                2000L,
                idempotencyKey1,
                "Test transfer"
        );

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("Should return 404 when receiver wallet not found")
    void transfer_WhenReceiverNotFound_ShouldReturn404() throws Exception {
        UUID nonExistentWalletId = UUID.randomUUID();
        TransferRequest request = new TransferRequest(
                walletId1,
                nonExistentWalletId,
                2000L,
                idempotencyKey1,
                "Test transfer"
        );

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("Should use default description when description is null")
    void transfer_WithNullDescription_ShouldUseDefaultDescription() throws Exception {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                2000L,
                idempotencyKey1,
                null
        );

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        assertEquals(1, transactionRepository.count());
    }

    @Test
    @DisplayName("Should return 400 when validation fails - missing fromWalletId")
    void transfer_WithMissingFromWalletId_ShouldReturn400() throws Exception {
        String invalidJson = """
                {
                    "toWalletId": "%s",
                    "amount": 2000,
                    "idempotencyKey": "%s",
                    "description": "Test"
                }
                """.formatted(walletId2, idempotencyKey1);

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").exists());
    }

    @Test
    @DisplayName("Should return 400 when validation fails - zero amount")
    void transfer_WithZeroAmount_ShouldReturn400() throws Exception {
        TransferRequest request = new TransferRequest(
                walletId1,
                walletId2,
                0L,
                idempotencyKey1,
                "Test transfer"
        );

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").exists());
    }

    // ========== GET /idempotency-key Tests ==========

    @Test
    @DisplayName("Should generate idempotency key")
    void generateIdempotencyKey_ShouldReturnUUID() throws Exception {
        mockMvc.perform(get("/idempotency-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idempotencyKey").exists())
                .andExpect(jsonPath("$.idempotencyKey").isString());
    }

    @Test
    @DisplayName("Should generate unique idempotency keys on each call")
    void generateIdempotencyKey_ShouldGenerateUniqueKeys() throws Exception {
        String response1 = mockMvc.perform(get("/idempotency-key"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String response2 = mockMvc.perform(get("/idempotency-key"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertNotEquals(response1, response2);
    }
}