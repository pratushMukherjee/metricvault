package com.metricvault.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable DTO for transaction creation requests.
 * Java records mirror Scala case classes: immutable, value-based,
 * with automatic equals/hashCode/toString.
 */
public record TransactionRequest(
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        BigDecimal amount,

        @NotBlank(message = "Merchant is required")
        String merchant,

        String category,

        @NotNull(message = "Timestamp is required")
        Instant timestamp
) {
}
