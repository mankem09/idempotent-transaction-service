
package com.fde.transaction;

import com.fde.transaction.model.Transaction;
import com.fde.transaction.model.TransactionType;
import com.fde.transaction.repository.TransactionRepository;
import com.fde.transaction.service.IdempotencyService;
import org.junit.jupiter.api.Test;
import com.fde.transaction.processor.DuplicateTransactionException;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class IdempotencyServiceTest {

    @Test
    void shouldRejectDuplicateIdempotencyKey() {

        TransactionRepository repository = new TransactionRepository();
        IdempotencyService service = new IdempotencyService(repository);

        Transaction first = new Transaction(
                "TXN-101",
                "REQ-101",
                "ACC-101",
                1,
                TransactionType.CREDIT,
                new BigDecimal("100.00"),
                "INR",
                "KEY-101"
        );

        Transaction second = new Transaction(
                "TXN-102",
                "REQ-102",
                "ACC-101",
                2,
                TransactionType.DEBIT,
                new BigDecimal("50.00"),
                "INR",
                "KEY-101"
        );

        service.register(first);

        assertThrows(
                DuplicateTransactionException.class,
                () -> service.register(second)
        );

        assertEquals(1, repository.count());
    }


    @Test
    void shouldRejectDuplicateTransactionId() {

        TransactionRepository repository = new TransactionRepository();
        IdempotencyService service = new IdempotencyService(repository);

        Transaction first = new Transaction(
                "TXN-201",
                "REQ-201",
                "ACC-201",
                1,
                TransactionType.CREDIT,
                new BigDecimal("200.00"),
                "INR",
                "KEY-201"
        );

        Transaction second = new Transaction(
                "TXN-201",
                "REQ-202",
                "ACC-201",
                2,
                TransactionType.DEBIT,
                new BigDecimal("50.00"),
                "INR",
                "KEY-202"
        );

        service.register(first);

        assertThrows(
                DuplicateTransactionException.class,
                () -> service.register(second)
        );

        assertEquals(1, repository.count());
    }

}
