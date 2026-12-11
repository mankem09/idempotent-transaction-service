
package com.fde.transaction;

import com.fde.transaction.model.Transaction;
import com.fde.transaction.model.TransactionType;
import com.fde.transaction.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ValidationServiceTest {

    private ValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new ValidationService();
    }

    private Transaction createValidTransaction() {
        return new Transaction(
                "TXN001",
                "REQ001",
                "ACC001",
                1,
                TransactionType.CREDIT,
                new BigDecimal("100"),
                "INR",
                "KEY001"
        );
    }

    @Test
    void shouldAcceptValidTransaction() {
        Transaction transaction = createValidTransaction();

        assertDoesNotThrow(
                () -> validationService.validate(transaction)
        );
    }

    @Test
    void shouldRejectNullTransaction() {
        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(null)
        );
    }

    @Test
    void shouldRejectMissingTransactionId() {
        Transaction transaction = new Transaction(
                " ", "REQ001", "ACC001", 1,
                TransactionType.CREDIT,
                new BigDecimal("100"), "INR", "KEY001"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(transaction)
        );
    }

    @Test
    void shouldRejectMissingRequestId() {
        Transaction transaction = new Transaction(
                "TXN001", "", "ACC001", 1,
                TransactionType.CREDIT,
                new BigDecimal("100"), "INR", "KEY001"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(transaction)
        );
    }

    @Test
    void shouldRejectMissingAccountId() {
        Transaction transaction = new Transaction(
                "TXN001", "REQ001", " ", 1,
                TransactionType.CREDIT,
                new BigDecimal("100"), "INR", "KEY001"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(transaction)
        );
    }

    @Test
    void shouldRejectInvalidSequenceNumber() {
        Transaction transaction = new Transaction(
                "TXN001", "REQ001", "ACC001", 0,
                TransactionType.CREDIT,
                new BigDecimal("100"), "INR", "KEY001"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(transaction)
        );
    }

    @Test
    void shouldRejectMissingTransactionType() {
        Transaction transaction = new Transaction(
                "TXN001", "REQ001", "ACC001", 1,
                null,
                new BigDecimal("100"), "INR", "KEY001"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(transaction)
        );
    }

    @Test
    void shouldRejectZeroAmount() {
        Transaction transaction = new Transaction(
                "TXN001", "REQ001", "ACC001", 1,
                TransactionType.CREDIT,
                BigDecimal.ZERO, "INR", "KEY001"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(transaction)
        );
    }

    @Test
    void shouldRejectNegativeAmount() {
        Transaction transaction = new Transaction(
                "TXN001", "REQ001", "ACC001", 1,
                TransactionType.CREDIT,
                new BigDecimal("-100"), "INR", "KEY001"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(transaction)
        );
    }

    @Test
    void shouldRejectNullAmount() {
        Transaction transaction = new Transaction(
                "TXN001", "REQ001", "ACC001", 1,
                TransactionType.CREDIT,
                null, "INR", "KEY001"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validationService.validate(transaction)
        );
    }
}
