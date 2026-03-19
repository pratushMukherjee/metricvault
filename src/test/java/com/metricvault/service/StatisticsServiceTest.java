package com.metricvault.service;

import com.metricvault.model.StatisticsResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the O(1) sliding-window statistics engine.
 * Tests cover: computation, expired buckets, concurrent access,
 * empty state, and BigDecimal precision.
 */
class StatisticsServiceTest {

    private StatisticsService statisticsService;

    @BeforeEach
    void setUp() {
        statisticsService = new StatisticsService();
    }

    @Test
    void shouldReturnEmptyStatisticsWhenNoTransactions() {
        StatisticsResponse stats = statisticsService.getStatistics();

        assertEquals(0, stats.count());
        assertEquals("0.00", stats.sum());
        assertEquals("0.00", stats.avg());
        assertEquals("0.00", stats.min());
        assertEquals("0.00", stats.max());
    }

    @Test
    void shouldComputeStatisticsForSingleTransaction() {
        Instant now = Instant.now();
        statisticsService.recordTransaction(new BigDecimal("100.50"), now);

        StatisticsResponse stats = statisticsService.getStatistics();

        assertEquals(1, stats.count());
        assertEquals("100.50", stats.sum());
        assertEquals("100.50", stats.avg());
        assertEquals("100.50", stats.min());
        assertEquals("100.50", stats.max());
    }

    @Test
    void shouldComputeStatisticsForMultipleTransactions() {
        Instant now = Instant.now();
        statisticsService.recordTransaction(new BigDecimal("100.00"), now);
        statisticsService.recordTransaction(new BigDecimal("200.00"), now);
        statisticsService.recordTransaction(new BigDecimal("300.00"), now);

        StatisticsResponse stats = statisticsService.getStatistics();

        assertEquals(3, stats.count());
        assertEquals("600.00", stats.sum());
        assertEquals("200.00", stats.avg());
        assertEquals("100.00", stats.min());
        assertEquals("300.00", stats.max());
    }

    @Test
    void shouldIgnoreExpiredBuckets() {
        // Record a transaction 120 seconds ago (well outside the 60-second window)
        Instant expired = Instant.now().minusSeconds(120);
        statisticsService.recordTransaction(new BigDecimal("999.99"), expired);

        StatisticsResponse stats = statisticsService.getStatistics();

        assertEquals(0, stats.count());
        assertEquals("0.00", stats.sum());
    }

    @Test
    void shouldHandleBigDecimalPrecisionCorrectly() {
        Instant now = Instant.now();
        // 0.1 + 0.2 should equal 0.3 exactly with BigDecimal (unlike floating-point)
        statisticsService.recordTransaction(new BigDecimal("0.10"), now);
        statisticsService.recordTransaction(new BigDecimal("0.20"), now);

        StatisticsResponse stats = statisticsService.getStatistics();

        assertEquals("0.30", stats.sum());
        assertEquals("0.15", stats.avg());
    }

    @Test
    void shouldHandleConcurrentTransactionsCorrectly() throws InterruptedException {
        int threadCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(threadCount);
        Instant now = Instant.now();

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    statisticsService.recordTransaction(new BigDecimal("10.00"), now);
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        StatisticsResponse stats = statisticsService.getStatistics();

        assertEquals(threadCount, stats.count());
        assertEquals("500.00", stats.sum());
        assertEquals("10.00", stats.avg());
    }

    @Test
    void shouldResetAllBuckets() {
        Instant now = Instant.now();
        statisticsService.recordTransaction(new BigDecimal("100.00"), now);

        statisticsService.reset();
        StatisticsResponse stats = statisticsService.getStatistics();

        assertEquals(0, stats.count());
        assertEquals("0.00", stats.sum());
    }

    @Test
    void shouldHandleTransactionsAcrossDifferentSeconds() {
        Instant now = Instant.now();
        Instant oneSecondAgo = now.minusSeconds(1);
        Instant twoSecondsAgo = now.minusSeconds(2);

        statisticsService.recordTransaction(new BigDecimal("10.00"), now);
        statisticsService.recordTransaction(new BigDecimal("20.00"), oneSecondAgo);
        statisticsService.recordTransaction(new BigDecimal("30.00"), twoSecondsAgo);

        StatisticsResponse stats = statisticsService.getStatistics();

        assertEquals(3, stats.count());
        assertEquals("60.00", stats.sum());
        assertEquals("20.00", stats.avg());
        assertEquals("10.00", stats.min());
        assertEquals("30.00", stats.max());
    }
}
