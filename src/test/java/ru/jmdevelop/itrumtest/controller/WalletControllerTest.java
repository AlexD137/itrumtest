package ru.jmdevelop.itrumtest.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ru.jmdevelop.itrumtest.dto.ApiResponse;
import ru.jmdevelop.itrumtest.dto.WalletOperationRequest;
import ru.jmdevelop.itrumtest.entity.OperationType;
import ru.jmdevelop.itrumtest.entity.Wallet;
import ru.jmdevelop.itrumtest.service.EventSourcingWalletService;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletControllerTest {

    @Mock
    private EventSourcingWalletService walletService;

    @InjectMocks
    private WalletController walletController;

    @Test
    void processOperation_ShouldReturnWallet() {
        // Given
        UUID walletId = UUID.randomUUID();
        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(OperationType.DEPOSIT)
                .amount(new BigDecimal("1000.00"))
                .build();

        Wallet expectedWallet = Wallet.builder()
                .id(walletId)
                .balance(new BigDecimal("1000.00"))
                .version(1L)
                .build();

        when(walletService.processOperation(any(WalletOperationRequest.class)))
                .thenReturn(expectedWallet);

        // When
        ResponseEntity<ApiResponse<Wallet>> response = walletController.processOperation(request);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().isSuccess());
        assertEquals(expectedWallet, response.getBody().getData());
        verify(walletService).processOperation(request);
    }

    @Test
    void getWallet_ShouldReturnWallet() {
        // Given
        UUID walletId = UUID.randomUUID();
        Wallet expectedWallet = Wallet.builder()
                .id(walletId)
                .balance(new BigDecimal("1500.00"))
                .version(1L)
                .build();

        when(walletService.getWallet(walletId)).thenReturn(expectedWallet);

        // When
        ResponseEntity<ApiResponse<Wallet>> response = walletController.getWallet(walletId);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().isSuccess());
        assertEquals(expectedWallet, response.getBody().getData());
        verify(walletService).getWallet(walletId);
    }
}