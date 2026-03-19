package com.metricvault.controller;

import com.metricvault.model.Transaction;
import com.metricvault.model.TransactionRequest;
import com.metricvault.service.TransactionService;
import com.metricvault.service.TransactionService.CreateResult;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for transaction CRUD operations.
 * Uses pattern matching on sealed types (Java 17+) for control flow,
 * paralleling Scala's match expressions on sealed traits.
 */
@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    /**
     * POST /api/v1/transactions — Create a new transaction.
     * Returns 201 Created on success, 204 No Content if the transaction is too old
     * (outside the 60-second sliding window), or 422 if validation fails.
     */
    @PostMapping
    public ResponseEntity<Transaction> createTransaction(@Valid @RequestBody TransactionRequest request) {
        CreateResult result = transactionService.createTransaction(request);

        // Pattern matching on sealed interface — mirrors Scala's match on ADTs
        if (result instanceof CreateResult.Created created) {
            return ResponseEntity.status(HttpStatus.CREATED).body(created.transaction());
        } else if (result instanceof CreateResult.Expired) {
            return ResponseEntity.noContent().build();
        }

        // Unreachable due to sealed interface exhaustiveness
        return ResponseEntity.internalServerError().build();
    }

    /**
     * GET /api/v1/transactions — List all transactions (paginated).
     */
    @GetMapping
    public ResponseEntity<Page<Transaction>> listTransactions(Pageable pageable) {
        return ResponseEntity.ok(transactionService.findAll(pageable));
    }

    /**
     * GET /api/v1/transactions/{id} — Retrieve a single transaction by ID.
     * Uses Optional.map for functional-style response construction.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getTransaction(@PathVariable Long id) {
        return transactionService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * DELETE /api/v1/transactions — Clear all transactions and reset statistics.
     */
    @DeleteMapping
    public ResponseEntity<Void> deleteAllTransactions() {
        transactionService.deleteAll();
        return ResponseEntity.noContent().build();
    }
}
