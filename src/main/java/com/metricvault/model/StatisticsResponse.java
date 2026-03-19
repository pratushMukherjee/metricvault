package com.metricvault.model;

import java.math.BigDecimal;

/**
 * Immutable DTO for statistics responses.
 * All monetary values are represented as strings to preserve BigDecimal precision
 * in JSON serialization (avoids floating-point representation).
 *
 * This record parallels a Scala case class — immutable, pattern-matchable, value-based.
 */
public record StatisticsResponse(
        long count,
        String sum,
        String avg,
        String min,
        String max
) {

    /**
     * Factory method for constructing from BigDecimal values.
     * Converts monetary values to strings for safe JSON serialization.
     */
    public static StatisticsResponse of(long count, BigDecimal sum, BigDecimal avg,
                                         BigDecimal min, BigDecimal max) {
        return new StatisticsResponse(
                count,
                sum.toPlainString(),
                avg.toPlainString(),
                min.toPlainString(),
                max.toPlainString()
        );
    }

    /**
     * Returns an empty statistics response when no transactions exist in the window.
     */
    public static StatisticsResponse empty() {
        return new StatisticsResponse(0, "0.00", "0.00", "0.00", "0.00");
    }
}
