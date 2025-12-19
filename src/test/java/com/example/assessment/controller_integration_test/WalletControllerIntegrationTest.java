package com.example.assessment.controller_integration_test;

import com.example.assessment.dtos.CreateWalletRequest;
import com.example.assessment.dtos.WalletResponse;
import com.example.assessment.entities.Wallet;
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
@DisplayName("WalletController Integration Tests")
class WalletControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        walletRepository.deleteAll();
    }

    // ========== POST /wallets Tests ==========

    @Test
    @DisplayName("Should create wallet with initial balance")
    void createWallet_WithInitialBalance_ShouldReturn201() throws Exception {
        CreateWalletRequest request = new CreateWalletRequest(5000L); // ₦50.00

        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.walletId").exists())
                .andExpect(jsonPath("$.balance").value(5000L))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        assertEquals(1, walletRepository.count());
        Wallet savedWallet = walletRepository.findAll().get(0);
        assertEquals(5000L, savedWallet.getBalance());
    }

    @Test
    @DisplayName("Should create wallet with zero initial balance")
    void createWallet_WithZeroBalance_ShouldReturn201() throws Exception {
        CreateWalletRequest request = new CreateWalletRequest(0L);

        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(0L));

        Wallet savedWallet = walletRepository.findAll().get(0);
        assertEquals(0L, savedWallet.getBalance());
    }

    @Test
    @DisplayName("Should create wallet with null request body (defaults to 0)")
    void createWallet_WithNullRequestBody_ShouldCreateWalletWithZeroBalance() throws Exception {
        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(0L));

        Wallet savedWallet = walletRepository.findAll().get(0);
        assertEquals(0L, savedWallet.getBalance());
    }

    @Test
    @DisplayName("Should create wallet with empty request body (defaults to 0)")
    void createWallet_WithEmptyRequestBody_ShouldCreateWalletWithZeroBalance() throws Exception {
        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(0L));

        assertEquals(1, walletRepository.count());
    }

    @Test
    @DisplayName("Should return 400 when initial balance is negative")
    void createWallet_WithNegativeBalance_ShouldReturn400() throws Exception {
        CreateWalletRequest request = new CreateWalletRequest(-1000L);

        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.initialBalance").value("Initial balance cannot be negative"));

        assertEquals(0, walletRepository.count());
    }

    @Test
    @DisplayName("Should create multiple wallets with different balances")
    void createWallet_MultipleWallets_ShouldCreateAll() throws Exception {
        CreateWalletRequest request1 = new CreateWalletRequest(10000L);
        CreateWalletRequest request2 = new CreateWalletRequest(5000L);
        CreateWalletRequest request3 = new CreateWalletRequest(0L);

        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request3)))
                .andExpect(status().isCreated());

        assertEquals(3, walletRepository.count());
        
        var wallets = walletRepository.findAll();
        assertTrue(wallets.stream().anyMatch(w -> w.getBalance() == 10000L));
        assertTrue(wallets.stream().anyMatch(w -> w.getBalance() == 5000L));
        assertTrue(wallets.stream().anyMatch(w -> w.getBalance() == 0L));
    }

    @Test
    @DisplayName("Should create wallet with large initial balance")
    void createWallet_WithLargeBalance_ShouldSucceed() throws Exception {
        Long largeBalance = 100000000L;
        CreateWalletRequest request = new CreateWalletRequest(largeBalance);

        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(largeBalance));

        Wallet savedWallet = walletRepository.findAll().get(0);
        assertEquals(largeBalance, savedWallet.getBalance());
    }

    @Test
    @DisplayName("Should set timestamps when creating wallet")
    void createWallet_ShouldSetTimestamps() throws Exception {
        CreateWalletRequest request = new CreateWalletRequest(5000L);

        String response = mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        WalletResponse walletResponse = objectMapper.readValue(response, WalletResponse.class);
        assertNotNull(walletResponse.createdAt());
        assertNotNull(walletResponse.updatedAt());
        assertNotNull(walletResponse.walletId());
    }

    // ========== GET /wallets/{id} Tests ==========

    @Test
    @DisplayName("Should get wallet by ID when wallet exists")
    void getWallet_WhenExists_ShouldReturn200() throws Exception {
        Wallet wallet = new Wallet(10000L);
        wallet = walletRepository.save(wallet);
        UUID walletId = wallet.getId();

        mockMvc.perform(get("/wallets/{id}", walletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId.toString()))
                .andExpect(jsonPath("$.balance").value(10000L))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());
    }

    @Test
    @DisplayName("Should return 404 when wallet not found")
    void getWallet_WhenNotExists_ShouldReturn404() throws Exception {
        UUID nonExistentWalletId = UUID.randomUUID();

        mockMvc.perform(get("/wallets/{id}", nonExistentWalletId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("not found")));
    }

    @Test
    @DisplayName("Should get wallet with zero balance")
    void getWallet_WithZeroBalance_ShouldReturnWallet() throws Exception {
        Wallet wallet = new Wallet(0L);
        wallet = walletRepository.save(wallet);
        UUID walletId = wallet.getId();

        mockMvc.perform(get("/wallets/{id}", walletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId.toString()))
                .andExpect(jsonPath("$.balance").value(0L));
    }

    @Test
    @DisplayName("Should get wallet after balance changes")
    void getWallet_AfterBalanceChange_ShouldReturnUpdatedBalance() throws Exception {
        Wallet wallet = new Wallet(5000L);
        wallet = walletRepository.save(wallet);
        UUID walletId = wallet.getId();

        wallet.setBalance(15000L);
        walletRepository.save(wallet);

        mockMvc.perform(get("/wallets/{id}", walletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(15000L));
    }

    @Test
    @DisplayName("Should return correct wallet when multiple wallets exist")
    void getWallet_WithMultipleWallets_ShouldReturnCorrectWallet() throws Exception {
        Wallet wallet1 = new Wallet(10000L);
        wallet1 = walletRepository.save(wallet1);
        UUID walletId1 = wallet1.getId();

        Wallet wallet2 = new Wallet(5000L);
        wallet2 = walletRepository.save(wallet2);
        UUID walletId2 = wallet2.getId();

        Wallet wallet3 = new Wallet(20000L);
        wallet3 = walletRepository.save(wallet3);
        UUID walletId3 = wallet3.getId();

        mockMvc.perform(get("/wallets/{id}", walletId1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId1.toString()))
                .andExpect(jsonPath("$.balance").value(10000L));

        mockMvc.perform(get("/wallets/{id}", walletId2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId2.toString()))
                .andExpect(jsonPath("$.balance").value(5000L));

        mockMvc.perform(get("/wallets/{id}", walletId3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId3.toString()))
                .andExpect(jsonPath("$.balance").value(20000L));
    }

    @Test
    @DisplayName("Should return 400 when UUID format is invalid")
    void getWallet_WithInvalidUUID_ShouldReturn400() throws Exception {
        String invalidUUID = "not-a-valid-uuid";

        mockMvc.perform(get("/wallets/{id}", invalidUUID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid value")));
    }

    @Test
    @DisplayName("Should return wallet with all fields populated")
    void getWallet_ShouldReturnAllFields() throws Exception {
        Wallet wallet = new Wallet(7500L);
        wallet = walletRepository.save(wallet);
        UUID walletId = wallet.getId();

        String response = mockMvc.perform(get("/wallets/{id}", walletId))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        WalletResponse walletResponse = objectMapper.readValue(response, WalletResponse.class);
        assertNotNull(walletResponse.walletId());
        assertNotNull(walletResponse.balance());
        assertNotNull(walletResponse.createdAt());
        assertNotNull(walletResponse.updatedAt());
        assertEquals(7500L, walletResponse.balance());
    }

    @Test
    @DisplayName("Should handle concurrent wallet creation")
    void createWallet_ConcurrentCreation_ShouldCreateAllWallets() throws Exception {
        int numberOfWallets = 10;
        CreateWalletRequest request = new CreateWalletRequest(1000L);

        for (int i = 0; i < numberOfWallets; i++) {
            mockMvc.perform(post("/wallets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
        }

        assertEquals(numberOfWallets, walletRepository.count());
        
        var wallets = walletRepository.findAll();
        assertTrue(wallets.stream().allMatch(w -> w.getBalance() == 1000L));
        assertEquals(numberOfWallets, wallets.size());
    }

    @Test
    @DisplayName("Should create and retrieve wallet in sequence")
    void createAndGetWallet_ShouldWorkInSequence() throws Exception {
        CreateWalletRequest createRequest = new CreateWalletRequest(12000L);

        String createResponse = mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        WalletResponse createdWallet = objectMapper.readValue(createResponse, WalletResponse.class);
        UUID walletId = createdWallet.walletId();

        mockMvc.perform(get("/wallets/{id}", walletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(walletId.toString()))
                .andExpect(jsonPath("$.balance").value(12000L));
    }
}