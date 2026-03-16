package com.iispl.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import com.iispl.entity.Transaction.BatchStatus;

public final class SettlementBatch {

    private final String batchId;
    private final LocalDateTime batchDateTime;
    private final String bankName;
    private static BatchStatus status ;
    private final List<Transaction> transactions;//composition.

    private SettlementBatch(Builder builder, BatchStatus status) {

        this.batchId = builder.batchId;
        this.batchDateTime = builder.batchDateTime;
        this.bankName = builder.bankName;
		this.status = status;
        this.transactions = List.copyOf(builder.transactions);

        validateUniqueTxnIds(this.transactions);
    }

    // Builder

    public static class Builder {

        private final String batchId;
        private final LocalDateTime batchDateTime;
        private final List<Transaction> transactions = new ArrayList<>();
        private String bankName;

        public Builder(String batchId, LocalDateTime batchDateTime,BatchStatus status) {

            this.batchId = requireNonBlank(batchId, "batchId");
            this.batchDateTime = Objects.requireNonNull(batchDateTime, "batchDateTime");
        }

        public Builder addTransaction(Transaction txn) {

            Objects.requireNonNull(txn, "transaction");
            transactions.add(txn);
            return this;
        }

        public Builder addAll(List<Transaction> txns) {

            Objects.requireNonNull(txns);
            transactions.addAll(txns);
            return this;
        }

        public Builder setBankName(String bankName) {

            this.bankName = bankName;
            return this;
        }

        public SettlementBatch build() {

            return new SettlementBatch(this, status);
        }
    }

    // Derived Methods
    public BatchStatus getStatus() {
        return status;
    }

    public int getRecordCount() {

        return transactions.size();
    }

    public BigDecimal getTotalAmount() {

        BigDecimal total = BigDecimal.ZERO;

        for (Transaction t : transactions) {

            total = total.add(t.getAmount());
        }

        return total;
    }

    public String getBatchId() {
        return batchId;
    }

    public String getBankName() {
        return bankName;
    }

    public LocalDateTime getBatchDateTime() {
        return batchDateTime;
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }

    // Validation

    private static void validateUniqueTxnIds(List<Transaction> txns) {

        Set<String> ids = new HashSet<>();

        for (Transaction t : txns) {

            if (!ids.add(t.getTxnId())) {

                throw new IllegalArgumentException(
                        "Duplicate transaction in batch: " + t.getTxnId()
                );
            }
        }
    }

    private static String requireNonBlank(String s, String field) {

        if (s == null || s.trim().isEmpty()) {

            throw new IllegalArgumentException(field + " must be non blank");
        }

        return s.trim();
    }

    @Override
    public String toString() {

        return "SettlementBatch{" +
                "batchId='" + batchId + '\'' +
                ", batchDateTime=" + batchDateTime +
                ", recordCount=" + getRecordCount() +
                ", totalAmount=" + getTotalAmount() +
                '}';
    }
}