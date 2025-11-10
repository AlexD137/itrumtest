package ru.jmdevelop.itrumtest.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import ru.jmdevelop.itrumtest.dto.WalletOperationRequest;
import ru.jmdevelop.itrumtest.entity.OperationType;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(locations  =  "classpath:application-test.properties")
class WalletControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void depositOperation_ShouldReturnWallet() throws Exception {
        UUID walletId = UUID.randomUUID();
        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(OperationType.DEPOSIT)
                .amount(new BigDecimal("1000.00"))
                .build();

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(walletId.toString()))
                .andExpect(jsonPath("$.data.balance").value(1000.00));
    }

    @Test
    void withdrawOperation_ShouldReturnWallet() throws Exception {
        UUID walletId = UUID.randomUUID();

        WalletOperationRequest depositRequest = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(OperationType.DEPOSIT)
                .amount(new BigDecimal("1000.00"))
                .build();

        mockMvc.perform(post("/api/v1/wallet")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(depositRequest)));

        WalletOperationRequest withdrawRequest = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(OperationType.WITHDRAW)
                .amount(new BigDecimal("500.00"))
                .build();

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(withdrawRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.balance").value(500.00));
    }

    @Test
    void withdrawOperation_WithInsufficientFunds_ShouldReturnError() throws Exception {
        UUID walletId = UUID.randomUUID();
        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(OperationType.WITHDRAW)
                .amount(new BigDecimal("500.00"))
                .build();

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("Insufficient funds"));
    }

    @Test
    void getWallet_ShouldReturnWallet() throws Exception {
        UUID walletId = UUID.randomUUID();


        WalletOperationRequest depositRequest = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(OperationType.DEPOSIT)
                .amount(new BigDecimal("1500.00"))
                .build();

        mockMvc.perform(post("/api/v1/wallet")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(depositRequest)));

        mockMvc.perform(get("/api/v1/wallets/{walletId}", walletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(walletId.toString()))
                .andExpect(jsonPath("$.data.balance").value(1500.00));
    }

    @Test
    void getWallet_NotFound_ShouldReturnError() throws Exception {
        UUID nonExistentWalletId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/wallets/{walletId}", nonExistentWalletId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("Wallet not found: " + nonExistentWalletId));
    }

    @Test
    void depositOperation_WithInvalidAmount_ShouldReturnError() throws Exception {
        UUID walletId = UUID.randomUUID();
        WalletOperationRequest request = WalletOperationRequest.builder()
                .walletId(walletId)
                .operationType(OperationType.DEPOSIT)
                .amount(new BigDecimal("-100.00"))
                .build();

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void depositOperation_WithMissingWalletId_ShouldReturnError() throws Exception {
        WalletOperationRequest request = WalletOperationRequest.builder()
                .operationType(OperationType.DEPOSIT)
                .amount(new BigDecimal("1000.00"))
                .build();

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void depositOperation_WithInvalidJson_ShouldReturnError() throws Exception {
        String invalidJson = "{ invalid json }";

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("Invalid JSON format"));
    }
}