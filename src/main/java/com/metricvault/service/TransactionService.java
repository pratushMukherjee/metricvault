package com.metricvault.service;

import com.metricvault.exception.InvalidTransactionException;
import com.metricvault.model.Transaction;
import com.metricvault.model.TransactionRequest;
import com.metricvault.repository.TransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Business logic for transaction management.
 * Uses Optional instead of null (paralleling Scala's Option type)
 * and delegates to StatisticsService for O(1) sliding-window aggregation.
 */
@Service
public class TransactionService {

    private static final Duration SLIDING_WINDOW = Duration.ofSeconds(60);

    private final TransactionRepository transactionRepository;
    private final StatisticsService statisticsService;

    public TransactionService(TransactionRepository transactionRepository,
                              StatisticsService statisticsService) {
        this.transactionRepository = transactionRepository;
        this.statisticsService = statisticsService;
    }

    /**
     * Sealed result type for transaction creation — mirrors Scala's sealed trait / ADT pattern.
     * Enables exhaustive pattern matching on the outcome.
     */
    public sealed interface CreateResult permits CreateResult.Created, CreateResult.Expired {
        record Created(Transaction transaction) implements CreateResult {}
        record Expired() implements CreateResult {}
    }

    /**
     * Validate, persist, and register a new transaction.
     *
     * @return Created if successful, Expired if the timestamp is outside the sliding window
     * @throws InvalidTransactionException if the timestamp is in the future
     */
    public CreateResult createTransaction(TransactionRequest request) {
        Instant now = Instant.now();

        // Reject transactions with future timestamps
        if (request.timestamp().isAfter(now)) {
            throw new InvalidTransactionException("Transaction timestamp cannot be in the future");
        }

        // Transactions older than 60 seconds are outside the sliding window
        if (Duration.between(request.timestamp(), now).compareTo(SLIDING_WINDOW) > 0) {
            return new CreateResult.Expired();
        }

        Transaction transaction = Transaction.of(
                request.amount(),
                request.merchant(),
                request.category(),
                request.timestamp()
        );

        Transaction saved = transactionRepository.save(transaction);

        // Register in the O(1) statistics engine
        statisticsService.recordTransaction(saved.getAmount(), saved.getTimestamp());

        return new CreateResult.Created(saved);
    }

    /**
     * Retrieve a transaction by ID, returning Optional (not null).
     * Parallels Scala's Option[Transaction].
     */
    public Optional<Transaction> findById(Long id) {
        return transactionRepository.findById(id);
    }

    /**
     * Paginated listing of all transactions, newest first.
     */
    public Page<Transaction> findAll(Pageable pageable) {
        return transactionRepository.findAllByOrderByTimestampDesc(pageable);
    }

    /**
     * Clear all transactions and reset the statistics engine.
     */
    public void deleteAll() {
        transactionRepository.deleteAll();
        statisticsService.reset();
    }
}
