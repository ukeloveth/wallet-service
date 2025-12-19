package com.example.assessment.controllers;


import com.example.assessment.dtos.CreateWalletRequest;
import com.example.assessment.dtos.WalletResponse;
import com.example.assessment.services.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for wallet operations
 */
@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
@Tag(name = "Wallet Management", description = "APIs for managing wallets")
public class WalletController {

    private final WalletService walletService;

    @PostMapping
    @Operation(summary = "Create a new wallet", description = "Creates a new wallet with optional initial balance")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Wallet created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<WalletResponse> createWallet(
            @Valid @RequestBody(required = false) CreateWalletRequest request) {
        
        CreateWalletRequest walletRequest = request != null ? request : new CreateWalletRequest(0L);
        WalletResponse response = walletService.createWallet(walletRequest);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get wallet details", description = "Retrieves wallet information by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Wallet found"),
        @ApiResponse(responseCode = "404", description = "Wallet not found")
    })
    public ResponseEntity<WalletResponse> getWallet(
            @Parameter(description = "Wallet UUID") @PathVariable UUID id) {
        WalletResponse response = walletService.getWalletResponse(id);
        return ResponseEntity.ok(response);
    }
}