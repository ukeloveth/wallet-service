package com.example.assessment.controllers;


import com.example.assessment.dtos.TransactionRequest;
import com.example.assessment.dtos.TransactionResponse;
import com.example.assessment.dtos.TransferRequest;
import com.example.assessment.services.WalletService;
import com.example.assessment.utils.WalletUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for transaction operations
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Transaction Management", description = "APIs for wallet transactions and transfers")
public class TransactionController {

    private final WalletService walletService;

    @PostMapping("/transactions")
    @Operation(summary = "Credit or Debit a wallet", 
               description = "Applies a credit or debit transaction to a wallet with idempotency support")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Transaction processed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid transaction request"),
        @ApiResponse(responseCode = "404", description = "Wallet not found"),
        @ApiResponse(responseCode = "409", description = "Duplicate transaction (idempotency)")
    })
    public ResponseEntity<TransactionResponse> applyTransaction(
            @Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = walletService.applyTransaction(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/transfers")
    @Operation(summary = "Transfer between wallets", 
               description = "Atomically transfers money from one wallet to another with idempotency support")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Transfer completed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid transfer request"),
        @ApiResponse(responseCode = "404", description = "Wallet not found"),
        @ApiResponse(responseCode = "409", description = "Duplicate transfer (idempotency)")
    })
    public ResponseEntity<TransactionResponse> transfer(
            @Valid @RequestBody TransferRequest request) {
        TransactionResponse response = walletService.transfer(request);
        return ResponseEntity.ok(response);
    }


    @GetMapping("/idempotency-key")
    @Operation(summary = "Generate a unique idempotency key",
            description = "Returns a new UUID that can be used as an idempotency key for transactions")
    @ApiResponse(responseCode = "200", description = "Idempotency key generated")
    public ResponseEntity<Map<String, String>> generateIdempotencyKey() {
        String idempotencyKey = WalletUtils.generateIdempotencyKey();
        return ResponseEntity.ok(Map.of("idempotencyKey", idempotencyKey));
    }
}