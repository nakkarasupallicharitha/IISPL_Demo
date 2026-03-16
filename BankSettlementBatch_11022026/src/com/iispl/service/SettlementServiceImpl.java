package com.iispl.service;

import com.iispl.dao.TransactionDao;
import com.iispl.dao.SettlementBatchDao;
import com.iispl.daoimpl.TransactionDaoImpl;
import com.iispl.daoimpl.SettlementBatchDaoImpl;
import com.iispl.entity.*;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class SettlementServiceImpl implements SettlementServices {

    private final TransactionDao txnDao = new TransactionDaoImpl();
    private final SettlementBatchDao batchDao = new SettlementBatchDaoImpl();

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    // NPCI SWITCH (Transaction Entry)

    @Override
    public void addTransaction(Transaction.Channel channel,
                               BigDecimal amount,
                               Transaction.DrCr drcr,
                               Transaction.Status status,
                               String fromBank,
                               String toBank) {
    	if(fromBank.equalsIgnoreCase(toBank)){
    	    System.out.println("Invalid Transaction: Same bank transfer not allowed.");
    	    return;
    	}if(amount.compareTo(BigDecimal.ZERO) <= 0){
    	    System.out.println("Invalid Transaction: Amount must be greater than zero.");
    	    return;
    	}

        String txnId = "TXN-" + UUID.randomUUID().toString().substring(0,8);

        Transaction txn = new Transaction(
                txnId,
                channel,
                amount,
                Instant.now(),
                drcr,
                status,
                null,
                fromBank,
                toBank
        );

        txnDao.insertTransaction(txn);

        System.out.println("Transaction Added : " + txnId);
    }

    // BATCH PROCESSING (NPCI Clearing House)

    @Override
    public void createBatch() {

        
        List<Transaction> eligible = txnDao.getEligibleTransactions();

        if (eligible.isEmpty()) {
            System.out.println("No eligible transactions for settlement.");
            return;
        }

        LocalDateTime batchTime = LocalDateTime.now();

     // group transactions by bank
     Map<String, List<Transaction>> bankGroups = new HashMap<>();

     for(Transaction txn : eligible){

    	 String bank;

    	 if(txn.getDrCr() == Transaction.DrCr.DR){
    	     bank = txn.getFromBank();
    	 }else{
    	     bank = txn.getToBank();
    	 }

         bankGroups.computeIfAbsent(bank,k->new ArrayList<>()).add(txn);
     }

     // create batch per bank
     for(Map.Entry<String,List<Transaction>> entry : bankGroups.entrySet()){

         String bank = entry.getKey();
         List<Transaction> txns = entry.getValue();

         String batchId = "BATCH-" + System.currentTimeMillis();

         batchDao.createBatch(batchId,bank,batchTime);

         for(Transaction txn : txns){
             txnDao.updateBatchId(txn.getTxnId(),batchId);
         }

         System.out.println("Batch Created : " + batchId + " (" + bank + ")");
     }
    }
    @Override
    public Map<String, BigDecimal> generateNpcClearingReport(String batchId){

    	List<Transaction> txns = txnDao.getTransactionsByBatchId(batchId);

        BigDecimal totalDebitAll = BigDecimal.ZERO;
        BigDecimal totalCreditAll = BigDecimal.ZERO;

        Map<String,Integer> drCount = new HashMap<>();
        Map<String,Integer> crCount = new HashMap<>();

        Map<String,BigDecimal> totalDebit = new HashMap<>();
        Map<String,BigDecimal> totalCredit = new HashMap<>();

        for(Transaction txn : txns){

            

            String fromBank = txn.getFromBank();
            String toBank = txn.getToBank();
            BigDecimal amount = txn.getAmount();

            if(txn.getDrCr() == Transaction.DrCr.DR){

                drCount.put(fromBank, drCount.getOrDefault(fromBank,0)+1);

                totalDebit.put(
                        fromBank,
                        totalDebit.getOrDefault(fromBank,BigDecimal.ZERO).add(amount)
                );

                crCount.put(toBank, crCount.getOrDefault(toBank,0)+1);

                totalCredit.put(
                        toBank,
                        totalCredit.getOrDefault(toBank,BigDecimal.ZERO).add(amount)
                );

                totalDebitAll = totalDebitAll.add(amount);
                totalCreditAll = totalCreditAll.add(amount);

            }
            else{

                drCount.put(toBank, drCount.getOrDefault(toBank,0)+1);

                totalDebit.put(
                        toBank,
                        totalDebit.getOrDefault(toBank,BigDecimal.ZERO).add(amount)
                );

                crCount.put(fromBank, crCount.getOrDefault(fromBank,0)+1);

                totalCredit.put(
                        fromBank,
                        totalCredit.getOrDefault(fromBank,BigDecimal.ZERO).add(amount)
                );

                totalDebitAll = totalDebitAll.add(amount);
                totalCreditAll = totalCreditAll.add(amount);
            }
        }

        // settlement validation
        if(totalDebitAll.compareTo(totalCreditAll) != 0){

            System.out.println("\nSETTLEMENT ERROR : Debit and Credit mismatch!");
            System.out.println("Total Debit  : " + totalDebitAll);
            System.out.println("Total Credit : " + totalCreditAll);
            System.out.println("Settlement cannot proceed.");

            return new HashMap<>();
        }

        Set<String> banks = new HashSet<>();
        banks.addAll(drCount.keySet());
        banks.addAll(crCount.keySet());

        Map<String,BigDecimal> netMap = new HashMap<>();
        System.out.println("\nBatch : " + batchId);
        System.out.println("\n================ NPCI CLEARING HOUSE REPORT ================");

        System.out.println("--------------------------------------------------------------------------------------");
        System.out.printf("%-10s %-8s %-8s %-15s %-15s %-12s\n",
                "BANK","DR TXNS","CR TXNS","TOTAL DEBIT","TOTAL CREDIT","NET POSITION");
        System.out.println("--------------------------------------------------------------------------------------");

        for(String bank : banks){

            int dr = drCount.getOrDefault(bank,0);
            int cr = crCount.getOrDefault(bank,0);

            BigDecimal debit = totalDebit.getOrDefault(bank,BigDecimal.ZERO);
            BigDecimal credit = totalCredit.getOrDefault(bank,BigDecimal.ZERO);

            BigDecimal net = credit.subtract(debit);

            netMap.put(bank,net);

            System.out.printf("%-10s %-8d %-8d %-15.2f %-15.2f %s%.2f\n",
                    bank,dr,cr,debit,credit,
                    net.compareTo(BigDecimal.ZERO)>=0?"+":"",net);
        }

        System.out.println("--------------------------------------------------------------------------------------");

        return netMap;
    }
    @Override
    public void generateRbiSettlementReport(String batchId){

        Map<String,BigDecimal> bankLedger = generateNpcClearingReport(batchId);

        System.out.println("\n================ RBI FINAL SETTLEMENT ================");

        System.out.println("-------------------------------------------------------");
        System.out.printf("%-10s %-10s %-10s\n","Bank","Action","Amount");
        System.out.println("-------------------------------------------------------");

        for(Map.Entry<String,BigDecimal> entry : bankLedger.entrySet()){

            String bank = entry.getKey();
            BigDecimal net = entry.getValue();

            if(net.compareTo(BigDecimal.ZERO)>0){
                System.out.printf("%-10s %-10s %-10.2f\n",bank,"CREDIT",net);
            }
            else if(net.compareTo(BigDecimal.ZERO)<0){
                System.out.printf("%-10s %-10s %-10.2f\n",bank,"DEBIT",net.abs());
            }
        }

        System.out.println("-------------------------------------------------------");
    }
    // PASSBOOK VIEW (ALL TRANSACTIONS)

    @Override
    public void getAllTransactions(){

        List<Transaction> list = txnDao.getAllTransactions();

        System.out.println(
"---------------------------------------------------------------------------------------------------------------------------");

        System.out.printf("%-15s %-16s %-10s %-10s %-8s %-12s %-12s %-10s %-15s\n",
                "Txn ID","Date Time","From","To","Channel","Debit","Credit","Status","Batch");

        System.out.println(
"---------------------------------------------------------------------------------------------------------------------------");
     // Convert transaction amount to ledger format (Debit/Credit columns)
        for(Transaction txn : list){

            String debit="0.00";
            String credit="0.00";

            if(txn.getDrCr()==Transaction.DrCr.DR)
                debit=txn.getAmount().toString();
            else
                credit=txn.getAmount().toString();

            String time = formatter.format(
                    txn.getTxnTime()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime()
            );

            System.out.printf("%-15s %-16s %-10s %-10s %-8s %-12s %-12s %-10s %-15s\n",
                    txn.getTxnId(),
                    time,
                    txn.getFromBank(),
                    txn.getToBank(),
                    txn.getChannel(),
                    debit,
                    credit,
                    txn.getStatus(),
                    txn.getBatchId());
        }
    }

    // TRANSACTIONS BY BATCH (FULL TABLE)

    @Override
    public void getTransactionsByBatch(String batchId){

    	 List<Transaction> list = txnDao.getTransactionsByBatchId(batchId);

    	    if(list.isEmpty()){
    	        System.out.println("No transactions found for this batch.");
    	        return;
    	    }

    	    System.out.println(
    	    		"----------------------------------------------------------------------------------------------------");

    	    		System.out.printf("%-15s %-12s %-10s %-10s %-10s\n",
    	    		        "TxnID","Amount","From","To","Status");

    	    		System.out.println(
    	    		"----------------------------------------------------------------------------------------------------");

    	    		for(Transaction txn : list){

    	    		    System.out.printf("%-15s %-12.2f %-10s %-10s %-10s\n",
    	    		            txn.getTxnId(),
    	    		            txn.getAmount(),
    	    		            txn.getFromBank(),
    	    		            txn.getToBank(),
    	    		            txn.getStatus());
    	    		}
    }

    // ALL BATCHES

    @Override
    public void getAllBatches(){

        Map<String, Timestamp> batches = batchDao.getAllBatchesWithDate();

        if(batches.isEmpty()){
            System.out.println("\nNo settlement batches created yet.");
            return;
        }

        System.out.println("\n==================== SETTLEMENT BATCH SUMMARY ====================");

        System.out.println("-----------------------------------------------------------------------");
        System.out.printf("%-22s %-18s %-15s %-15s\n",
                "Batch ID","Batch Date","Total Txns","Total Amount");
        System.out.println("-----------------------------------------------------------------------");

        for(Map.Entry<String,Timestamp> entry : batches.entrySet()){

            String batchId = entry.getKey();

            String batchDate = formatter.format(
                    entry.getValue().toInstant()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime()
            );

            List<Transaction> txns = txnDao.getTransactionsByBatchId(batchId);

            int totalTxns = txns.size();

            BigDecimal totalAmount = BigDecimal.ZERO;

            for(Transaction txn : txns){
                totalAmount = totalAmount.add(txn.getAmount());
            }

            System.out.printf("%-22s %-18s %-15d %-15.2f\n",
                    batchId,batchDate,totalTxns,totalAmount);
        }

        System.out.println("-----------------------------------------------------------------------");
    }
}