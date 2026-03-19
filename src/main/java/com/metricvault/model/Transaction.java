package com.metricvault.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * JPA entity representing a financial transaction.
 * Uses BigDecimal for monetary amounts to avoid floating-point precision issues.
 */
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_transactions_timestamp", columnList = "timestamp"),
        @Index(name = "idx_transactions_merchant", columnList = "merchant")
})
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false)
    private String merchant;

    @Column(length = 100)
    private String category;

    @Column(nullable = false)
    private Instant timestamp;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Transaction() {
        // JPA requires a no-arg constructor
    }

    /**
     * Factory method following functional creation pattern (similar to Scala's apply).
     */
    public static Transaction of(BigDecimal amount, String merchant, String category, Instant timestamp) {
        Transaction tx = new Transaction();
        tx.amount = amount;
        tx.merchant = merchant;
        tx.category = category;
        tx.timestamp = timestamp;
        tx.createdAt = Instant.now();
        return tx;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getMerchant() {
        return merchant;
    }

    public String getCategory() {
        return category;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "Transaction{id=%d, amount=%s, merchant='%s', category='%s', timestamp=%s}"
                .formatted(id, amount, merchant, category, timestamp);
    }
}
