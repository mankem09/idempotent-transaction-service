
package com.fde.transaction.processor;

import com.fde.transaction.model.Account;
import com.fde.transaction.model.Transaction;
import com.fde.transaction.model.TransactionStatus;
import com.fde.transaction.model.TransactionType;
import com.fde.transaction.repository.AccountRepository;
import com.fde.transaction.repository.TransactionRepository;
import com.fde.transaction.service.IdempotencyService;
import com.fde.transaction.service.ValidationService;

import java.math.BigDecimal;
import com.fde.transaction.service.RetryService;

public class TransactionProcessor {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final ValidationService validationService;
    private final IdempotencyService idempotencyService;
    private final RetryService retryService;
    private int simulatedFailures;

    public TransactionProcessor(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            ValidationService validationService,
            IdempotencyService idempotencyService) {

        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.validationService = validationService;
        this.idempotencyService = idempotencyService;
        this.retryService = new RetryService(3);
    }


    private void processAttempt(Transaction transaction) {

        Account account = accountRepository
                .findById(transaction.getAccountId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Account not found"));

        transaction.setStatus(TransactionStatus.PROCESSING);

        simulateTransientFailure();

        BigDecimal balance = account.getBalance();

        if (transaction.getType() == TransactionType.CREDIT) {
            account.setBalance(balance.add(transaction.getAmount()));

        } else if (transaction.getType() == TransactionType.DEBIT) {

            if (balance.compareTo(transaction.getAmount()) < 0) {
                throw new IllegalArgumentException("Insufficient balance");
            }

            account.setBalance(balance.subtract(transaction.getAmount()));
        }

        transaction.setStatus(TransactionStatus.PROCESSED);
    }

    public void processWithRetry(Transaction transaction) {

        validationService.validate(transaction);

        if (idempotencyService.isDuplicate(transaction)) {
            throw new DuplicateTransactionException("Duplicate transaction");
        }

        int attempt = 1;

        while (true) {
            try {
                processAttempt(transaction);

                idempotencyService.register(transaction);
                return;

            } catch (TransientProcessingException  exception) {

                if (retryService.shouldRetry(attempt)) {

                    transaction.setStatus(TransactionStatus.RETRY_PENDING);
                    attempt++;

                } else {

                    transaction.setStatus(TransactionStatus.FAILED);
                    transactionRepository.save(transaction);
                    throw exception;
                }
            }catch (RuntimeException exception) {

                transaction.setStatus(TransactionStatus.FAILED);
                transactionRepository.save(transaction);

                throw exception;
            }
        }
    }

    public void setSimulatedFailures(int simulatedFailures) {
        this.simulatedFailures = simulatedFailures;
    }
    private void simulateTransientFailure() {

        if (simulatedFailures > 0) {
            simulatedFailures--;

            throw new TransientProcessingException("Simulated temporary failure");
        }
    }

}
