
package com.fde.transaction.repository;

import com.fde.transaction.model.Transaction;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class TransactionRepository {

    private final Map<String, Transaction> transactions =
            new ConcurrentHashMap<>();

    private final Map<String, Transaction> idempotencyRecords =
            new ConcurrentHashMap<>();

    public void save(Transaction transaction) {

        transactions.put(transaction.getTransactionId(), transaction);

        idempotencyRecords.put(
                transaction.getIdempotencyKey(), transaction);
    }

    public void update(Transaction transaction) {
        transactions.put(transaction.getTransactionId(), transaction);
    }

    public Optional<Transaction> findById(String transactionId) {
        return Optional.ofNullable(transactions.get(transactionId));
    }

    public Optional<Transaction> findByIdempotencyKey(String idempotencyKey) {
        return Optional.ofNullable(idempotencyRecords.get(idempotencyKey));
    }

    public boolean existsById(String transactionId) {
        return transactions.containsKey(transactionId);
    }

    public boolean existsByIdempotencyKey(String idempotencyKey) {
        return idempotencyRecords.containsKey(idempotencyKey);
    }

    public int count() {
        return transactions.size();
    }
}
