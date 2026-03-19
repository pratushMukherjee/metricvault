package com.metricvault.service;

import com.metricvault.model.StatisticsResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * O(1) sliding-window statistics engine using a circular buffer of 60 one-second buckets.
 *
 * Algorithm:
 *   - Time is divided into 1-second buckets (array of 60).
 *   - Bucket index = epochSecond % 60
 *   - Each bucket stores: epochSecond (for staleness detection), count, sum, min, max.
 *   - On transaction: compute index, compare epochSecond.
 *       - If bucket matches, merge the new value.
 *       - If bucket is stale, reset and initialize with the new value.
 *   - On statistics query: iterate all 60 buckets, skip stale ones, aggregate fresh ones.
 *
 * Thread safety is achieved via AtomicReferenceArray with immutable Bucket records.
 * This mirrors functional concurrency patterns common in Scala (immutable + CAS).
 */
@Service
public class StatisticsService {

    private static final int BUCKET_COUNT = 60;
    private static final int WINDOW_SECONDS = 60;

    /**
     * Immutable bucket — parallels a Scala case class.
     * Immutability ensures thread-safe reads without locks.
     */
    private record Bucket(
            long epochSecond,
            long count,
            BigDecimal sum,
            BigDecimal min,
            BigDecimal max
    ) {
        static Bucket empty() {
            return new Bucket(0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        static Bucket init(long epochSecond, BigDecimal amount) {
            return new Bucket(epochSecond, 1, amount, amount, amount);
        }

        Bucket merge(BigDecimal amount) {
            return new Bucket(
                    this.epochSecond,
                    this.count + 1,
                    this.sum.add(amount),
                    this.min.compareTo(amount) <= 0 ? this.min : amount,
                    this.max.compareTo(amount) >= 0 ? this.max : amount
            );
        }
    }

    private final AtomicReferenceArray<Bucket> buckets;

    public StatisticsService() {
        this.buckets = new AtomicReferenceArray<>(BUCKET_COUNT);
        for (int i = 0; i < BUCKET_COUNT; i++) {
            buckets.set(i, Bucket.empty());
        }
    }

    /**
     * Register a transaction amount at the given timestamp.
     * Uses compare-and-swap (CAS) for lock-free thread safety.
     */
    public void recordTransaction(BigDecimal amount, Instant timestamp) {
        long epochSecond = timestamp.getEpochSecond();
        int index = (int) (epochSecond % BUCKET_COUNT);

        // CAS loop: retry until the atomic update succeeds
        while (true) {
            Bucket current = buckets.get(index);
            Bucket updated;

            if (current.epochSecond() == epochSecond) {
                // Same second — merge into existing bucket
                updated = current.merge(amount);
            } else {
                // Stale or different second — reset bucket
                updated = Bucket.init(epochSecond, amount);
            }

            if (buckets.compareAndSet(index, current, updated)) {
                break;
            }
            // CAS failed (another thread updated) — retry
        }
    }

    /**
     * Compute aggregate statistics over the last 60 seconds.
     * O(1) time complexity: always iterates exactly 60 buckets.
     */
    public StatisticsResponse getStatistics() {
        long now = Instant.now().getEpochSecond();
        long windowStart = now - WINDOW_SECONDS + 1;

        long totalCount = 0;
        BigDecimal totalSum = BigDecimal.ZERO;
        BigDecimal globalMin = null;
        BigDecimal globalMax = null;

        for (int i = 0; i < BUCKET_COUNT; i++) {
            Bucket bucket = buckets.get(i);

            // Skip stale buckets (outside the 60-second window)
            if (bucket.count() == 0 || bucket.epochSecond() < windowStart) {
                continue;
            }

            totalCount += bucket.count();
            totalSum = totalSum.add(bucket.sum());

            // Functional-style min/max using Optional-like null handling
            if (globalMin == null || bucket.min().compareTo(globalMin) < 0) {
                globalMin = bucket.min();
            }
            if (globalMax == null || bucket.max().compareTo(globalMax) > 0) {
                globalMax = bucket.max();
            }
        }

        if (totalCount == 0) {
            return StatisticsResponse.empty();
        }

        BigDecimal avg = totalSum.divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP);

        return StatisticsResponse.of(
                totalCount,
                totalSum.setScale(2, RoundingMode.HALF_UP),
                avg,
                globalMin.setScale(2, RoundingMode.HALF_UP),
                globalMax.setScale(2, RoundingMode.HALF_UP)
        );
    }

    /**
     * Reset all buckets (used when clearing all transactions).
     */
    public void reset() {
        for (int i = 0; i < BUCKET_COUNT; i++) {
            buckets.set(i, Bucket.empty());
        }
    }
}
