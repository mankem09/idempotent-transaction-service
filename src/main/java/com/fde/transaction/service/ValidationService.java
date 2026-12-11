
package com.fde.transaction.service;

import com.fde.transaction.model.Transaction;

import java.math.BigDecimal;

public class ValidationService {

    public void validate(Transaction transaction) {

        if (transaction == null) {
            throw new IllegalArgumentException(
                    "Transaction cannot be null");
        }

        if (isBlank(transaction.getTransactionId())) {
            throw new IllegalArgumentException(
                    "Transaction ID is required");
        }

        if (isBlank(transaction.getRequestId())) {
            throw new IllegalArgumentException(
                    "Request ID is required");
        }

        if (isBlank(transaction.getAccountId())) {
            throw new IllegalArgumentException(
                    "Account ID is required");
        }

        if (transaction.getSequenceNumber() <= 0) {
            throw new IllegalArgumentException(
                    "Sequence number must be positive");
        }

        if (transaction.getType() == null) {
            throw new IllegalArgumentException(
                    "Transaction type is required");
        }

        if (transaction.getAmount() == null ||
                transaction.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Transaction amount must be greater than zero");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
