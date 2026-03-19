package com.metricvault.exception;

/**
 * Thrown when a transaction request fails validation beyond basic field constraints.
 * Examples: future timestamp, negative amount after custom business rules.
 */
public class InvalidTransactionException extends RuntimeException {

    public InvalidTransactionException(String message) {
        super(message);
    }
}
