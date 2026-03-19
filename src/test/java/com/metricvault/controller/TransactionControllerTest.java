package com.metricvault.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.metricvault.model.Transaction;
import com.metricvault.model.TransactionRequest;
import com.metricvault.service.TransactionService;
import com.metricvault.service.TransactionService.CreateResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for TransactionController using MockMvc.
 * Tests HTTP status codes, response bodies, and error handling.
 */
@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TransactionService transactionService;

    @Test
    void shouldReturn201WhenTransactionCreated() throws Exception {
        Instant now = Instant.now();
        TransactionRequest request = new TransactionRequest(
                new BigDecimal("42.99"), "Stripe Press", "Books", now
        );

        Transaction mockTx = Transaction.of(
                request.amount(), request.merchant(), request.category(), request.timestamp()
        );
        when(transactionService.createTransaction(any(TransactionRequest.class)))
                .thenReturn(new CreateResult.Created(mockTx));

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.merchant").value("Stripe Press"))
                .andExpect(jsonPath("$.amount").value(42.99));
    }

    @Test
    void shouldReturn204WhenTransactionExpired() throws Exception {
        Instant old = Instant.now().minusSeconds(120);
        TransactionRequest request = new TransactionRequest(
                new BigDecimal("10.00"), "OldMerchant", "Test", old
        );

        when(transactionService.createTransaction(any(TransactionRequest.class)))
                .thenReturn(new CreateResult.Expired());

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturn422WhenValidationFails() throws Exception {
        // Missing required fields — amount is null
        String invalidJson = """
                {
                    "merchant": "Test",
                    "timestamp": "%s"
                }
                """.formatted(Instant.now().toString());

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldReturnPaginatedTransactions() throws Exception {
        Transaction tx = Transaction.of(
                new BigDecimal("42.99"), "Stripe Press", "Books", Instant.now()
        );
        when(transactionService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(tx)));

        mockMvc.perform(get("/api/v1/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].merchant").value("Stripe Press"));
    }

    @Test
    void shouldReturn404WhenTransactionNotFound() throws Exception {
        when(transactionService.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/transactions/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn200WhenTransactionFound() throws Exception {
        Transaction tx = Transaction.of(
                new BigDecimal("50.00"), "GitHub", "Dev Tools", Instant.now()
        );
        when(transactionService.findById(1L)).thenReturn(Optional.of(tx));

        mockMvc.perform(get("/api/v1/transactions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchant").value("GitHub"));
    }
}
