package com.metricvault.repository;

import com.metricvault.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/**
 * Data access layer for transactions.
 * Spring Data JPA derives implementations from method signatures,
 * similar to how Scala's Slick or Doobie provide type-safe query construction.
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Find transactions within a time window, ordered by timestamp descending.
     */
    @Query("SELECT t FROM Transaction t WHERE t.timestamp >= :since ORDER BY t.timestamp DESC")
    List<Transaction> findTransactionsSince(@Param("since") Instant since);

    /**
     * Paginated retrieval of all transactions, ordered by timestamp descending.
     */
    Page<Transaction> findAllByOrderByTimestampDesc(Pageable pageable);
}
