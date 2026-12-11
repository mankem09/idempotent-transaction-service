package com.fde.transaction.service;
import com.fde.transaction.model.Transaction;
import com.fde.transaction.model.TransactionStatus;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import com.fde.transaction.processor.TransactionProcessor;

public class TransactionOrderingService {

    private final Map<String, Integer> lastProcessedSequence =
            new ConcurrentHashMap<>();
    private final Map<String, TreeMap<Integer, Transaction>> pendingTransactions =
            new ConcurrentHashMap<>();

    public int getLastProcessedSequence(String accountId) {
        return lastProcessedSequence.getOrDefault(accountId, 0);
    }

    public void updateLastProcessedSequence(
            String accountId, int sequenceNumber) {

        lastProcessedSequence.put(accountId, sequenceNumber);
    }

    public void addPendingTransaction(Transaction transaction) {

        String accountId = transaction.getAccountId();
        int sequenceNumber = transaction.getSequenceNumber();

        TreeMap<Integer, Transaction> pending =
                pendingTransactions.computeIfAbsent(
                        accountId, key -> new TreeMap<>());

        if (pending.containsKey(sequenceNumber)) {
            throw new IllegalStateException(
                    "Duplicate sequence number: " + sequenceNumber);
        }
        transaction.setStatus(TransactionStatus.PENDING);
        pending.put(sequenceNumber, transaction);
    }

    public Transaction getNextPendingTransaction(String accountId) {

        int nextSequence = getLastProcessedSequence(accountId) + 1;

        TreeMap<Integer, Transaction> pending =
                pendingTransactions.get(accountId);

        if (pending == null) {
            return null;
        }

        return pending.get(nextSequence);
    }

    public void removePendingTransaction(
            String accountId, int sequenceNumber) {

        TreeMap<Integer, Transaction> pending =
                pendingTransactions.get(accountId);

        if (pending != null) {
            pending.remove(sequenceNumber);
        }
    }

    public void submitTransaction(
            Transaction transaction,
            TransactionProcessor processor) {

        String accountId = transaction.getAccountId();

        int expectedSequence =
                getLastProcessedSequence(accountId) + 1;

        int actualSequence = transaction.getSequenceNumber();

        if (actualSequence < expectedSequence) {
            throw new IllegalStateException(
                    "Transaction sequence already processed");
        }

        if (actualSequence > expectedSequence) {
            addPendingTransaction(transaction);
            return;
        }

        try {
            processor.processWithRetry(transaction);

        } catch (RuntimeException exception) {

            transaction.setStatus(TransactionStatus.FAILED);

            System.out.println(
                    "Transaction failed: "
                            + transaction.getTransactionId()
                            + " Reason: " + exception.getMessage());
        }

        updateLastProcessedSequence(
                accountId, actualSequence);

        processPendingTransactions(accountId, processor);
    }
    private void processPendingTransactions(
            String accountId,
            TransactionProcessor processor) {

        Transaction nextTransaction;

        while ((nextTransaction =
                getNextPendingTransaction(accountId)) != null) {

            int sequenceNumber =
                    nextTransaction.getSequenceNumber();

            try {
                processor.processWithRetry(nextTransaction);

            } catch (RuntimeException exception) {

                nextTransaction.setStatus(TransactionStatus.FAILED);

                System.out.println(
                        "Transaction failed: "
                                + nextTransaction.getTransactionId()
                                + " Reason: " + exception.getMessage());
            }

            removePendingTransaction(accountId, sequenceNumber);

            updateLastProcessedSequence(accountId, sequenceNumber);
        }
    }
}