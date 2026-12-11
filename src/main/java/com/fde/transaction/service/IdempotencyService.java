
package com.fde.transaction.service;

import com.fde.transaction.model.Transaction;
import com.fde.transaction.repository.TransactionRepository;
import com.fde.transaction.processor.DuplicateTransactionException;

public class IdempotencyService {

    private final TransactionRepository transactionRepository;

    public IdempotencyService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public boolean isDuplicate(Transaction transaction) {

        return transactionRepository.existsById(
                transaction.getTransactionId())
                || transactionRepository.existsByIdempotencyKey(
                transaction.getIdempotencyKey());
    }

    public void register(Transaction transaction) {

        if (isDuplicate(transaction)) {
            throw new DuplicateTransactionException(
                    "Duplicate transaction detected. Transaction ID: "
                            + transaction.getTransactionId()
                            + ", Idempotency Key: "
                            + transaction.getIdempotencyKey());
        }

        transactionRepository.save(transaction);
    }
}
