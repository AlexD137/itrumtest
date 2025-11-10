package ru.jmdevelop.itrumtest.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.jmdevelop.itrumtest.dto.ApiResponse;
import ru.jmdevelop.itrumtest.dto.WalletOperationRequest;
import ru.jmdevelop.itrumtest.entity.Wallet;
import ru.jmdevelop.itrumtest.service.EventSourcingWalletService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class WalletController {

    private final EventSourcingWalletService walletService;

    @PostMapping("/wallet")
    public ResponseEntity<ApiResponse<Wallet>> processOperation(
            @Valid @RequestBody WalletOperationRequest request) {

        Wallet wallet = walletService.processOperation(request);
        return ResponseEntity.ok(ApiResponse.success(wallet));
    }

    @GetMapping("/wallets/{walletId}")
    public ResponseEntity<ApiResponse<Wallet>> getWallet(@PathVariable UUID walletId) {

        Wallet wallet = walletService.getWallet(walletId);
        return ResponseEntity.ok(ApiResponse.success(wallet));
    }
}