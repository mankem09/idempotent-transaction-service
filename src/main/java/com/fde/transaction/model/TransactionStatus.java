package com.fde.transaction.model;

public enum TransactionStatus {
    RECEIVED,
    PENDING,
    PROCESSING,
    PROCESSED,
    DUPLICATE,
    RETRY_PENDING,
    FAILED
}
