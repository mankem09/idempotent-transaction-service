
package com.fde.transaction;

import com.fde.transaction.model.Account;
import com.fde.transaction.model.Transaction;
import com.fde.transaction.model.TransactionStatus;
import com.fde.transaction.model.TransactionType;
import com.fde.transaction.processor.TransactionProcessor;
import com.fde.transaction.repository.AccountRepository;
import com.fde.transaction.repository.TransactionRepository;
import com.fde.transaction.service.IdempotencyService;
import com.fde.transaction.service.TransactionOrderingService;
import com.fde.transaction.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class TransactionOrderingServiceTest {

    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private TransactionProcessor processor;
    private TransactionOrderingService orderingService;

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

        orderingService = new TransactionOrderingService();
    }

    private Transaction createTransaction(
            String transactionId,
            String requestId,
            int sequence,
            TransactionType type,
            String amount,
            String key) {

        return new Transaction(
                transactionId,
                requestId,
                "ACC001",
                sequence,
                type,
                new BigDecimal(amount),
                "INR",
                key
        );
    }

    @Test
    void shouldHoldOutOfOrderTransactionUntilExpectedSequenceArrives() {

        Transaction second = createTransaction(
                "TXN002", "REQ002", 2,
                TransactionType.CREDIT, "200", "KEY002"
        );

        Transaction first = createTransaction(
                "TXN001", "REQ001", 1,
                TransactionType.CREDIT, "100", "KEY001"
        );

        orderingService.submitTransaction(second, processor);

        assertEquals(new BigDecimal("1000"),
                accountRepository.findById("ACC001").get().getBalance());

        assertEquals(TransactionStatus.PENDING, second.getStatus());

        orderingService.submitTransaction(first, processor);

        assertEquals(new BigDecimal("1300"),
                accountRepository.findById("ACC001").get().getBalance());

        assertEquals(2,
                orderingService.getLastProcessedSequence("ACC001"));
    }

    @Test
    void shouldProcessMultiplePendingTransactionsInSequence() {

        Transaction third = createTransaction(
                "TXN003", "REQ003", 3,
                TransactionType.CREDIT, "300", "KEY003"
        );

        Transaction second = createTransaction(
                "TXN002", "REQ002", 2,
                TransactionType.CREDIT, "200", "KEY002"
        );

        Transaction first = createTransaction(
                "TXN001", "REQ001", 1,
                TransactionType.CREDIT, "100", "KEY001"
        );

        orderingService.submitTransaction(third, processor);
        orderingService.submitTransaction(second, processor);

        assertEquals(new BigDecimal("1000"),
                accountRepository.findById("ACC001").get().getBalance());

        orderingService.submitTransaction(first, processor);

        assertEquals(new BigDecimal("1600"),
                accountRepository.findById("ACC001").get().getBalance());

        assertEquals(3,
                orderingService.getLastProcessedSequence("ACC001"));
    }

    @Test
    void shouldRejectDuplicateSequenceNumber() {

        Transaction firstPending = createTransaction(
                "TXN002", "REQ002", 2,
                TransactionType.CREDIT, "200", "KEY002"
        );

        Transaction secondPending = createTransaction(
                "TXN003", "REQ003", 2,
                TransactionType.CREDIT, "300", "KEY003"
        );

        orderingService.submitTransaction(firstPending, processor);

        assertThrows(IllegalStateException.class,
                () -> orderingService.submitTransaction(
                        secondPending, processor));
    }

    @Test
    void shouldRejectAlreadyProcessedSequence() {

        Transaction first = createTransaction(
                "TXN001", "REQ001", 1,
                TransactionType.CREDIT, "100", "KEY001"
        );

        Transaction oldTransaction = createTransaction(
                "TXN002", "REQ002", 1,
                TransactionType.CREDIT, "200", "KEY002"
        );

        orderingService.submitTransaction(first, processor);

        assertThrows(IllegalStateException.class,
                () -> orderingService.submitTransaction(
                        oldTransaction, processor));

        assertEquals(new BigDecimal("1100"),
                accountRepository.findById("ACC001").get().getBalance());
    }

    @Test
    void shouldContinueAfterPendingTransactionFails() {

        Transaction third = createTransaction(
                "TXN003", "REQ003", 3,
                TransactionType.CREDIT, "300", "KEY003"
        );

        Transaction second = createTransaction(
                "TXN002", "REQ002", 2,
                TransactionType.DEBIT, "5000", "KEY002"
        );

        Transaction first = createTransaction(
                "TXN001", "REQ001", 1,
                TransactionType.CREDIT, "100", "KEY001"
        );

        orderingService.submitTransaction(third, processor);
        orderingService.submitTransaction(second, processor);

        orderingService.submitTransaction(first, processor);

        assertEquals(TransactionStatus.FAILED, second.getStatus());
        assertEquals(TransactionStatus.PROCESSED, third.getStatus());

        assertEquals(new BigDecimal("1400"),
                accountRepository.findById("ACC001").get().getBalance());

        assertEquals(3,
                orderingService.getLastProcessedSequence("ACC001"));
    }

    @Test
    void shouldMarkTransactionFailedWhenProcessingFails() {

        Transaction transaction = createTransaction(
                "TXN001", "REQ001", 1,
                TransactionType.DEBIT, "5000", "KEY001"
        );

        orderingService.submitTransaction(transaction, processor);

        assertEquals(TransactionStatus.FAILED, transaction.getStatus());

        assertEquals(new BigDecimal("1000"),
                accountRepository.findById("ACC001").get().getBalance());

        assertEquals(1,
                orderingService.getLastProcessedSequence("ACC001"));
    }
}
