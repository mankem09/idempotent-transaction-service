package com.fde.transaction.model;

public class BatchProcessingSummary {

    private int totalTransactions;
    private int successfulTransactions;
    private int failedTransactions;
    private int duplicateTransactions;
    private int pendingTransactions;

    public int getTotalTransactions() {
        return totalTransactions;
    }

    public void setTotalTransactions(int totalTransactions) {
        this.totalTransactions = totalTransactions;
    }

    public int getSuccessfulTransactions() {
        return successfulTransactions;
    }

    public void setSuccessfulTransactions(int successfulTransactions) {
        this.successfulTransactions = successfulTransactions;
    }

    public int getFailedTransactions() {
        return failedTransactions;
    }

    public void setFailedTransactions(int failedTransactions) {
        this.failedTransactions = failedTransactions;
    }

    public int getDuplicateTransactions() {
        return duplicateTransactions;
    }

    public void setDuplicateTransactions(int duplicateTransactions) {
        this.duplicateTransactions = duplicateTransactions;
    }

    public int getPendingTransactions() {
        return pendingTransactions;
    }

    public void setPendingTransactions(int pendingTransactions) {
        this.pendingTransactions = pendingTransactions;
    }
}