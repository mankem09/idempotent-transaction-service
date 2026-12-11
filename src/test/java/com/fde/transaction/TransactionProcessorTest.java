
package com.fde.transaction;

import com.fde.transaction.model.*;
import com.fde.transaction.processor.TransactionProcessor;
import com.fde.transaction.processor.TransientProcessingException;
import com.fde.transaction.repository.*;
import com.fde.transaction.service.*;
import org.junit.jupiter.api.Test;
import com.fde.transaction.service.TransactionOrderingService;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransactionProcessorTest {

    @Test
    void shouldProcessCreditTransaction() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-101", new BigDecimal("1000.00"));
        accountRepository.save(account);

        Transaction transaction = new Transaction(
                "TXN-301", "REQ-301", "ACC-101", 1,
                TransactionType.CREDIT, new BigDecimal("500.00"),
                "INR", "KEY-301");

        processor.processWithRetry(transaction);

        assertEquals(new BigDecimal("1500.00"), account.getBalance());
        assertEquals(TransactionStatus.PROCESSED, transaction.getStatus());
    }

    @Test
    void shouldProcessDebitTransaction() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-102", new BigDecimal("1000.00"));
        accountRepository.save(account);

        Transaction transaction = new Transaction(
                "TXN-302", "REQ-302", "ACC-102", 1,
                TransactionType.DEBIT, new BigDecimal("300.00"),
                "INR", "KEY-302");

        processor.processWithRetry(transaction);

        assertEquals(new BigDecimal("700.00"), account.getBalance());
        assertEquals(TransactionStatus.PROCESSED, transaction.getStatus());
    }

    @Test
    void shouldRejectDebitWhenInsufficientBalance() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-103", new BigDecimal("1000.00"));
        accountRepository.save(account);

        Transaction transaction = new Transaction(
                "TXN-303", "REQ-303", "ACC-103", 1,
                TransactionType.DEBIT, new BigDecimal("1500.00"),
                "INR", "KEY-303");

        assertThrows(
                IllegalArgumentException.class,
                () -> processor.processWithRetry(transaction));

        assertEquals(new BigDecimal("1000.00"), account.getBalance());
        assertEquals(TransactionStatus.FAILED, transaction.getStatus());
    }

    @Test
    void shouldRetryAfterTemporaryFailureAndProcessSuccessfully() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-104", new BigDecimal("1000.00"));
        accountRepository.save(account);

        Transaction transaction = new Transaction(
                "TXN-304", "REQ-304", "ACC-104", 1,
                TransactionType.CREDIT, new BigDecimal("500.00"),
                "INR", "KEY-304");

        processor.setSimulatedFailures(1);
        processor.processWithRetry(transaction);

        assertEquals(new BigDecimal("1500.00"), account.getBalance());
        assertEquals(TransactionStatus.PROCESSED, transaction.getStatus());
        assertEquals(1, transactionRepository.count());
    }

    @Test
    void shouldMarkTransactionFailedAfterMaximumRetries() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-105", new BigDecimal("1000.00"));
        accountRepository.save(account);

        Transaction transaction = new Transaction(
                "TXN-305", "REQ-305", "ACC-105", 1,
                TransactionType.CREDIT, new BigDecimal("500.00"),
                "INR", "KEY-305");

        processor.setSimulatedFailures(3);

        assertThrows(
                TransientProcessingException.class,
                () -> processor.processWithRetry(transaction));

        assertEquals(new BigDecimal("1000.00"), account.getBalance());
        assertEquals(TransactionStatus.FAILED, transaction.getStatus());
        assertEquals(1, transactionRepository.count());
    }

    @Test
    void shouldNotRetryInsufficientBalance() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-106", new BigDecimal("1000.00"));
        accountRepository.save(account);

        Transaction transaction = new Transaction(
                "TXN-306", "REQ-306", "ACC-106", 1,
                TransactionType.DEBIT, new BigDecimal("1500.00"),
                "INR", "KEY-306");

        assertThrows(
                IllegalArgumentException.class,
                () -> processor.processWithRetry(transaction));

        assertEquals(new BigDecimal("1000.00"), account.getBalance());
        assertEquals(TransactionStatus.FAILED, transaction.getStatus());
        assertEquals(1, transactionRepository.count());
    }

    @Test
    void shouldProcessOutOfOrderTransactionsInSequence() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-107", new BigDecimal("700"));
        accountRepository.save(account);

        TransactionOrderingService orderingService =
                new TransactionOrderingService();

        Transaction txn3 = new Transaction(
                "TXN-403", "REQ-403", "ACC-107", 3,
                TransactionType.DEBIT, new BigDecimal("200"),
                "INR", "IDEM-403");

        Transaction txn1 = new Transaction(
                "TXN-401", "REQ-401", "ACC-107", 1,
                TransactionType.CREDIT, new BigDecimal("500"),
                "INR", "IDEM-401");

        Transaction txn2 = new Transaction(
                "TXN-402", "REQ-402", "ACC-107", 2,
                TransactionType.CREDIT, new BigDecimal("300"),
                "INR", "IDEM-402");

        orderingService.submitTransaction(txn3, processor);
        orderingService.submitTransaction(txn1, processor);
        orderingService.submitTransaction(txn2, processor);

        assertEquals(new BigDecimal("1300"), account.getBalance());
        assertEquals(TransactionStatus.PROCESSED, txn1.getStatus());
        assertEquals(TransactionStatus.PROCESSED, txn2.getStatus());
        assertEquals(TransactionStatus.PROCESSED, txn3.getStatus());
        assertEquals(3, orderingService.getLastProcessedSequence("ACC-107"));
    }

    @Test
    void shouldRejectDuplicateSequenceNumber() {
        TransactionOrderingService orderingService =
                new TransactionOrderingService();

        Transaction txn1 = new Transaction(
                "TXN-501", "REQ-501", "ACC-108", 2,
                TransactionType.CREDIT, new BigDecimal("500"),
                "INR", "IDEM-501");

        Transaction txn2 = new Transaction(
                "TXN-502", "REQ-502", "ACC-108", 2,
                TransactionType.CREDIT, new BigDecimal("300"),
                "INR", "IDEM-502");

        orderingService.addPendingTransaction(txn1);

        assertThrows(
                IllegalStateException.class,
                () -> orderingService.addPendingTransaction(txn2));
    }

    @Test
    void shouldMaintainIndependentSequencesForDifferentAccounts() {
        TransactionOrderingService orderingService =
                new TransactionOrderingService();

        Transaction account1Txn2 = new Transaction(
                "TXN-602", "REQ-602", "ACC-109", 2,
                TransactionType.CREDIT, new BigDecimal("200"),
                "INR", "IDEM-602");

        orderingService.addPendingTransaction(account1Txn2);

        assertEquals(TransactionStatus.PENDING, account1Txn2.getStatus());
        assertEquals(0, orderingService.getLastProcessedSequence("ACC-110"));
        assertEquals(0, orderingService.getLastProcessedSequence("ACC-109"));
    }

    @Test
    void shouldContinueProcessingWhenPendingTransactionFails() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-111", new BigDecimal("1000"));
        accountRepository.save(account);
    }

    @Test
    void shouldProcessMultipleTransactionsInBatch() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-701", new BigDecimal("1000"));
        accountRepository.save(account);

        Transaction txn1 = new Transaction(
                "TXN-701", "REQ-701", "ACC-701", 1,
                TransactionType.CREDIT, new BigDecimal("500"), "INR", "KEY-701");

        Transaction txn2 = new Transaction(
                "TXN-702", "REQ-702", "ACC-701", 2,
                TransactionType.DEBIT, new BigDecimal("200"), "INR", "KEY-702");

        Transaction txn3 = new Transaction(
                "TXN-703", "REQ-703", "ACC-701", 3,
                TransactionType.CREDIT, new BigDecimal("300"), "INR", "KEY-703");

        BatchProcessingService batchService = new BatchProcessingService();

        List<Transaction> transactions = new java.util.ArrayList<>();
        transactions.add(txn1);
        transactions.add(txn2);
        transactions.add(txn3);

        batchService.processBatch(transactions, processor);

        assertEquals(TransactionStatus.PROCESSED, txn1.getStatus());
        assertEquals(TransactionStatus.PROCESSED, txn2.getStatus());
        assertEquals(TransactionStatus.PROCESSED, txn3.getStatus());
        assertEquals(new BigDecimal("1600"), account.getBalance());
        assertEquals(3, transactionRepository.count());
    }

    @Test
    void shouldContinueBatchWhenOneTransactionFails() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        Account account = new Account("ACC-801", new BigDecimal("1000"));
        accountRepository.save(account);

        Transaction txn1 = new Transaction(
                "TXN-801", "REQ-801", "ACC-801", 1,
                TransactionType.CREDIT, new BigDecimal("500"), "INR", "KEY-801");

        Transaction txn2 = new Transaction(
                "TXN-802", "REQ-802", "ACC-801", 2,
                TransactionType.DEBIT, new BigDecimal("5000"), "INR", "KEY-802");

        Transaction txn3 = new Transaction(
                "TXN-803", "REQ-803", "ACC-801", 3,
                TransactionType.CREDIT, new BigDecimal("300"), "INR", "KEY-803");

        BatchProcessingService batchService = new BatchProcessingService();

        List<Transaction> transactions = new java.util.ArrayList<>();
        transactions.add(txn1);
        transactions.add(txn2);
        transactions.add(txn3);

        BatchProcessingSummary summary =
                batchService.processBatch(transactions, processor);

        assertEquals(3, summary.getTotalTransactions());
        assertEquals(2, summary.getSuccessfulTransactions());
        assertEquals(1, summary.getFailedTransactions());
        assertEquals(0, summary.getDuplicateTransactions());
        assertEquals(0, summary.getPendingTransactions());

        assertEquals(TransactionStatus.PROCESSED, txn1.getStatus());
        assertEquals(TransactionStatus.FAILED, txn2.getStatus());
        assertEquals(TransactionStatus.PROCESSED, txn3.getStatus());

        assertEquals(new BigDecimal("1800"), account.getBalance());
        assertEquals(3, transactionRepository.count());
    }

    @Test
    void shouldCountDuplicateTransactionsSeparatelyInBatch() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        accountRepository.save(new Account("ACC-901", new BigDecimal("1000")));

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        BatchProcessingService batchService = new BatchProcessingService();

        Transaction first = new Transaction(
                "TXN-901", "REQ-901", "ACC-901", 1,
                TransactionType.CREDIT, new BigDecimal("500"), "INR", "KEY-901");

        Transaction duplicate = new Transaction(
                "TXN-901", "REQ-902", "ACC-901", 2,
                TransactionType.CREDIT, new BigDecimal("500"), "INR", "KEY-901");

        List<Transaction> transactions = new java.util.ArrayList<>();
        transactions.add(first);
        transactions.add(duplicate);

        BatchProcessingSummary summary =
                batchService.processBatch(transactions, processor);

        assertEquals(2, summary.getTotalTransactions());
        assertEquals(1, summary.getSuccessfulTransactions());
        assertEquals(0, summary.getFailedTransactions());
        assertEquals(1, summary.getDuplicateTransactions());
        assertEquals(0, summary.getPendingTransactions());

        assertEquals(
                new BigDecimal("1500"),
                accountRepository.findById("ACC-901")
                        .orElseThrow(() -> new AssertionError("Account not found"))
                        .getBalance());
    }

    @Test
    void shouldContinueBatchWhenTransactionIsInvalid() {
        AccountRepository accountRepository = new AccountRepository();
        TransactionRepository transactionRepository = new TransactionRepository();

        accountRepository.save(new Account("ACC-902", new BigDecimal("1000")));

        ValidationService validationService = new ValidationService();
        IdempotencyService idempotencyService =
                new IdempotencyService(transactionRepository);

        TransactionProcessor processor = new TransactionProcessor(
                accountRepository, transactionRepository,
                validationService, idempotencyService);

        BatchProcessingService batchService = new BatchProcessingService();

        Transaction invalid = new Transaction(
                "TXN-902", "REQ-902", "ACC-902", 1,
                TransactionType.CREDIT, new BigDecimal("-100"), "INR", "KEY-902");

        Transaction valid = new Transaction(
                "TXN-903", "REQ-903", "ACC-902", 2,
                TransactionType.CREDIT, new BigDecimal("500"), "INR", "KEY-903");

        List<Transaction> transactions = new java.util.ArrayList<>();
        transactions.add(invalid);
        transactions.add(valid);

        BatchProcessingSummary summary =
                batchService.processBatch(transactions, processor);

        assertEquals(2, summary.getTotalTransactions());
        assertEquals(1, summary.getSuccessfulTransactions());
        assertEquals(1, summary.getFailedTransactions());
        assertEquals(0, summary.getDuplicateTransactions());

        assertEquals(
                new BigDecimal("1500"),
                accountRepository.findById("ACC-902")
                        .orElseThrow(() -> new AssertionError("Account not found"))
                        .getBalance());
    }

    @Test
    void shouldRejectNullTransactionList() {
        BatchProcessingService batchService = new BatchProcessingService();

        assertThrows(
                IllegalArgumentException.class,
                () -> batchService.processBatch(null, null));
    }
}
