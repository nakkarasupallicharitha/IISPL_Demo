package com.iispl.dao;

import com.iispl.entity.Transaction;
import java.util.List;
import java.util.Map;

public interface TransactionDao {

	void insertTransaction(Transaction txn);

	boolean isDuplicate(String txnId);

	List<Transaction> getAllTransactions();

	List<Transaction> getTransactionsByBatchId(String batchId);

	List<Transaction> getEligibleTransactions();

	void updateBatchId(String txnId, String batchId);

	Map<String, List<Transaction>> getTransactionsGroupedByBatch();
}