package com.fde.transaction.service;

import com.fde.transaction.model.Transaction;
import com.fde.transaction.model.TransactionStatus;
import com.fde.transaction.model.BatchProcessingSummary;
import com.fde.transaction.processor.TransactionProcessor;
import com.fde.transaction.processor.DuplicateTransactionException;
import java.util.List;
import java.util.logging.Logger;

public class BatchProcessingService {

    private static final Logger LOGGER =
            Logger.getLogger(BatchProcessingService.class.getName());

    public BatchProcessingSummary processBatch(
            List<Transaction> transactions,
            TransactionProcessor processor) {

        if (transactions == null) {
            throw new IllegalArgumentException(
                    "Transaction list cannot be null");
        }

        if (processor == null) {
            throw new IllegalArgumentException(
                    "Transaction processor cannot be null");
        }

        BatchProcessingSummary summary =
                new BatchProcessingSummary();

        summary.setTotalTransactions(transactions.size());

        for (Transaction transaction : transactions) {

            try {
                processor.processWithRetry(transaction);

            }  catch (DuplicateTransactionException exception) {

            transaction.setStatus(TransactionStatus.DUPLICATE);

            LOGGER.warning(
                    "DUPLICATE transaction detected: "
                            + transaction.getTransactionId());

            } catch (RuntimeException exception) {

                transaction.setStatus(TransactionStatus.FAILED);

                LOGGER.severe(
                        "FAILED transaction: " + transaction.getTransactionId()
                                + " Reason: " + exception.getMessage());
            }

            if (transaction.getStatus() == TransactionStatus.PROCESSED) {
                summary.setSuccessfulTransactions(
                        summary.getSuccessfulTransactions() + 1);

            } else if (transaction.getStatus() == TransactionStatus.FAILED) {
                summary.setFailedTransactions(
                        summary.getFailedTransactions() + 1);

            } else if (transaction.getStatus() == TransactionStatus.PENDING) {
                summary.setPendingTransactions(
                        summary.getPendingTransactions() + 1);

            } else if (transaction.getStatus() == TransactionStatus.DUPLICATE) {
                summary.setDuplicateTransactions(
                        summary.getDuplicateTransactions() + 1);
            }
        }
        LOGGER.info(
                "Batch processing completed. Total: "
                        + summary.getTotalTransactions()
                        + ", Successful: "
                        + summary.getSuccessfulTransactions()
                        + ", Failed: "
                        + summary.getFailedTransactions()
                        + ", Duplicates: "
                        + summary.getDuplicateTransactions()
                        + ", Pending: "
                        + summary.getPendingTransactions());
        return summary;
    }


}