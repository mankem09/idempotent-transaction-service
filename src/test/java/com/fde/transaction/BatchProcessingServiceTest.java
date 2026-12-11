
package com.fde.transaction;

import com.fde.transaction.model.Account;
import com.fde.transaction.model.BatchProcessingSummary;
import com.fde.transaction.model.Transaction;
import com.fde.transaction.model.TransactionStatus;
import com.fde.transaction.model.TransactionType;
import com.fde.transaction.processor.TransactionProcessor;
import com.fde.transaction.repository.AccountRepository;
import com.fde.transaction.repository.TransactionRepository;
import com.fde.transaction.service.BatchProcessingService;
import com.fde.transaction.service.IdempotencyService;
import com.fde.transaction.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BatchProcessingServiceTest {

    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private TransactionProcessor processor;
    private BatchProcessingService batchProcessingService;

    @BeforeEach
    void setUp() {

        accountRepository = new AccountRepository();
        transactionRepository = new TransactionRepository();

        accountRepository.save(
                new Account("ACC001", new BigDecimal("1000"))
        );

        processor = new TransactionProcessor(
                accountRepository,
                transactionRepository,
                new ValidationService(),
                new IdempotencyService(transactionRepository)
        );

        batchProcessingService = new BatchProcessingService();
    }

    private Transaction createTransaction(
            String transactionId,
            String requestId,
            TransactionType type,
            String amount,
            String key) {

        return new Transaction(
                transactionId,
                requestId,
                "ACC001",
                1,
                type,
                new BigDecimal(amount),
                "INR",
                key
        );
    }

    @Test
    void shouldProcessAllValidTransactionsInBatch() {

        Transaction credit = createTransaction(
                "TXN001", "REQ001",
                TransactionType.CREDIT, "200", "KEY001"
        );

        Transaction debit = createTransaction(
                "TXN002", "REQ002",
                TransactionType.DEBIT, "100", "KEY002"
        );

        List<Transaction> transactions = Arrays.asList(credit, debit);

        BatchProcessingSummary summary =
                batchProcessingService.processBatch(transactions, processor);

        assertEquals(2, summary.getTotalTransactions());
        assertEquals(2, summary.getSuccessfulTransactions());
        assertEquals(0, summary.getFailedTransactions());
        assertEquals(0, summary.getDuplicateTransactions());

        assertEquals(new BigDecimal("1100"),
                accountRepository.findById("ACC001").get().getBalance());
    }

    @Test
    void shouldIdentifyDuplicateTransactionsInBatch() {

        Transaction first = createTransaction(
                "TXN001", "REQ001",
                TransactionType.CREDIT, "200", "SAME_KEY"
        );

        Transaction duplicate = createTransaction(
                "TXN002", "REQ002",
                TransactionType.CREDIT, "200", "SAME_KEY"
        );

        BatchProcessingSummary summary =
                batchProcessingService.processBatch(
                        Arrays.asList(first, duplicate), processor);

        assertEquals(2, summary.getTotalTransactions());
        assertEquals(1, summary.getSuccessfulTransactions());
        assertEquals(1, summary.getDuplicateTransactions());
        assertEquals(0, summary.getFailedTransactions());

        assertEquals(TransactionStatus.PROCESSED, first.getStatus());
        assertEquals(TransactionStatus.DUPLICATE, duplicate.getStatus());

        assertEquals(new BigDecimal("1200"),
                accountRepository.findById("ACC001").get().getBalance());
    }

    @Test
    void shouldContinueBatchWhenOneTransactionFails() {

        Transaction valid = createTransaction(
                "TXN001", "REQ001",
                TransactionType.CREDIT, "200", "KEY001"
        );

        Transaction invalidBusinessTransaction = createTransaction(
                "TXN002", "REQ002",
                TransactionType.DEBIT, "5000", "KEY002"
        );

        Transaction anotherValid = createTransaction(
                "TXN003", "REQ003",
                TransactionType.CREDIT, "300", "KEY003"
        );

        BatchProcessingSummary summary =
                batchProcessingService.processBatch(
                        Arrays.asList(
                                valid,
                                invalidBusinessTransaction,
                                anotherValid
                        ), processor);

        assertEquals(3, summary.getTotalTransactions());
        assertEquals(2, summary.getSuccessfulTransactions());
        assertEquals(1, summary.getFailedTransactions());

        assertEquals(TransactionStatus.FAILED,
                invalidBusinessTransaction.getStatus());

        assertEquals(new BigDecimal("1500"),
                accountRepository.findById("ACC001").get().getBalance());
    }

    @Test
    void shouldRejectInvalidTransactionWithoutStoppingBatch() {

        Transaction invalid = createTransaction(
                "TXN001", "REQ001",
                TransactionType.CREDIT, "-100", "KEY001"
        );

        Transaction valid = createTransaction(
                "TXN002", "REQ002",
                TransactionType.CREDIT, "200", "KEY002"
        );

        BatchProcessingSummary summary =
                batchProcessingService.processBatch(
                        Arrays.asList(invalid, valid), processor);

        assertEquals(2, summary.getTotalTransactions());
        assertEquals(1, summary.getSuccessfulTransactions());
        assertEquals(1, summary.getFailedTransactions());

        assertEquals(TransactionStatus.FAILED, invalid.getStatus());
        assertEquals(TransactionStatus.PROCESSED, valid.getStatus());

        assertEquals(new BigDecimal("1200"),
                accountRepository.findById("ACC001").get().getBalance());
    }

    @Test
    void shouldReturnZeroSummaryForEmptyBatch() {

        BatchProcessingSummary summary =
                batchProcessingService.processBatch(
                        Collections.emptyList(), processor);

        assertEquals(0, summary.getTotalTransactions());
        assertEquals(0, summary.getSuccessfulTransactions());
        assertEquals(0, summary.getFailedTransactions());
        assertEquals(0, summary.getDuplicateTransactions());
        assertEquals(0, summary.getPendingTransactions());
    }

    @Test
    void shouldRejectNullTransactionList() {

        assertThrows(IllegalArgumentException.class,
                () -> batchProcessingService.processBatch(null, processor));
    }

    @Test
    void shouldRejectNullProcessor() {

        assertThrows(IllegalArgumentException.class,
                () -> batchProcessingService.processBatch(
                        Collections.emptyList(), null));
    }
}
