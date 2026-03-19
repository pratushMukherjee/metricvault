package com.metricvault.service;

import com.metricvault.exception.InvalidTransactionException;
import com.metricvault.model.Transaction;
import com.metricvault.model.TransactionRequest;
import com.metricvault.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for TransactionService.
 * Uses Mockito to isolate business logic from persistence and statistics layers.
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private StatisticsService statisticsService;

    @InjectMocks
    private TransactionService transactionService;

    @Test
    void shouldCreateValidTransaction() {
        Instant now = Instant.now();
        TransactionRequest request = new TransactionRequest(
                new BigDecimal("42.99"), "Stripe Press", "Books", now
        );

        Transaction mockSaved = Transaction.of(
                request.amount(), request.merchant(), request.category(), request.timestamp()
        );
        when(transactionRepository.save(any(Transaction.class))).thenReturn(mockSaved);

        var result = transactionService.createTransaction(request);

        assertInstanceOf(TransactionService.CreateResult.Created.class, result);
        var created = (TransactionService.CreateResult.Created) result;
        assertEquals(new BigDecimal("42.99"), created.transaction().getAmount());
        assertEquals("Stripe Press", created.transaction().getMerchant());

        verify(statisticsService).recordTransaction(eq(new BigDecimal("42.99")), eq(now));
    }

    @Test
    void shouldRejectFutureTimestamp() {
        Instant future = Instant.now().plusSeconds(3600);
        TransactionRequest request = new TransactionRequest(
                new BigDecimal("10.00"), "FutureMerchant", "Test", future
        );

        InvalidTransactionException ex = assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.createTransaction(request)
        );

        assertEquals("Transaction timestamp cannot be in the future", ex.getMessage());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void shouldReturnExpiredForOldTimestamp() {
        Instant old = Instant.now().minusSeconds(120);
        TransactionRequest request = new TransactionRequest(
                new BigDecimal("10.00"), "OldMerchant", "Test", old
        );

        var result = transactionService.createTransaction(request);

        assertInstanceOf(TransactionService.CreateResult.Expired.class, result);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void shouldReturnOptionalWhenFindingById() {
        Transaction mockTx = Transaction.of(
                new BigDecimal("50.00"), "TestMerchant", "Test", Instant.now()
        );
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(mockTx));
        when(transactionRepository.findById(999L)).thenReturn(Optional.empty());

        // Found case
        Optional<Transaction> found = transactionService.findById(1L);
        assertTrue(found.isPresent());
        assertEquals("TestMerchant", found.get().getMerchant());

        // Not found case — Optional.empty(), never null
        Optional<Transaction> notFound = transactionService.findById(999L);
        assertTrue(notFound.isEmpty());
    }

    @Test
    void shouldDeleteAllAndResetStatistics() {
        transactionService.deleteAll();

        verify(transactionRepository).deleteAll();
        verify(statisticsService).reset();
    }
}
