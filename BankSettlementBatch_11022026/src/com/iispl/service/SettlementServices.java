package com.iispl.service;

import java.math.BigDecimal;
import java.util.Map;

import com.iispl.entity.Transaction;

public interface SettlementServices {

    void addTransaction(Transaction.Channel channel,
                        BigDecimal amount,
                        Transaction.DrCr drcr,
                        Transaction.Status status,
                        String fromBank,
                        String toBank);

    void createBatch();

    void getAllTransactions();

    void getTransactionsByBatch(String batchId);

    void getAllBatches();
    Map<String, BigDecimal> generateNpcClearingReport(String batchId);

    void generateRbiSettlementReport(String batchId);
}