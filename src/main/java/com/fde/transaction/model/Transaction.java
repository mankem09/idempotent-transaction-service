
package com.fde.transaction.model;

import java.math.BigDecimal;

public class Transaction {

    private String transactionId;
    private String requestId;
    private String accountId;
    private int sequenceNumber;
    private TransactionType type;
    private BigDecimal amount;
    private TransactionStatus status;
    private String currency;
    private String idempotencyKey;

    public Transaction(
            String transactionId,
            String requestId,
            String accountId,
            int sequenceNumber,
            TransactionType type,
            BigDecimal amount,
            String currency,
            String idempotencyKey) {

        this.transactionId = transactionId;
        this.requestId = requestId;
        this.accountId = accountId;
        this.sequenceNumber = sequenceNumber;
        this.type = type;
        this.amount = amount;
        this.currency = currency;
        this.idempotencyKey = idempotencyKey;
        this.status = TransactionStatus.RECEIVED;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getAccountId() {
        return accountId;
    }

    public int getSequenceNumber() {
        return sequenceNumber;
    }

    public TransactionType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }

    public String getCurrency() {
        return currency;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }
}
