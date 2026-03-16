package com.iispl.daoimpl;

import com.iispl.dao.TransactionDao;
import com.iispl.entity.Transaction;
import com.iispl.entity.Transaction.Channel;
import com.iispl.entity.Transaction.DrCr;
import com.iispl.entity.Transaction.Status;
import com.iispl.connectionpool.ConnectionPool;

import java.sql.*;
import java.util.*;

public class TransactionDaoImpl implements TransactionDao {
	private static Set<String> txnCache = new HashSet<>();

    @Override
    public boolean isDuplicate(String txnId) {

        String sql = "SELECT txn_id FROM transactions WHERE txn_id=?";

        try (
                Connection connection = ConnectionPool.getDataSource().getConnection();
                PreparedStatement ps = connection.prepareStatement(sql)
        ) {

            ps.setString(1, txnId);

            ResultSet rs = ps.executeQuery();

            return rs.next();

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    @Override
    public void insertTransaction(Transaction txn) {

        if(txnCache.contains(txn.getTxnId())){

            System.out.println("Duplicate Transaction Detected. Transaction Rejected.");
            return;
        }

        txnCache.add(txn.getTxnId());

        String sql = "INSERT INTO transactions(txn_id,channel,amount,txn_time,dr_cr,status,from_bank,to_bank,batch_id) "
                   + "VALUES(?,?,?,?,?,?,?,?,?)";

       try (
                Connection connection = ConnectionPool.getDataSource().getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
  
        ){

            ps.setString(1, txn.getTxnId());
            ps.setString(2, txn.getChannel().name());
            ps.setBigDecimal(3, txn.getAmount());
            ps.setTimestamp(4, Timestamp.from(txn.getTxnTime()));
            ps.setString(5, txn.getDrCr().name());
            ps.setString(6, txn.getStatus().name());
            ps.setString(7, txn.getFromBank());
            ps.setString(8, txn.getToBank());
            ps.setString(9, txn.getBatchId());

            ps.executeUpdate();


        } catch(Exception e){

            e.printStackTrace();
        }
    }

    @Override
    public List<Transaction> getEligibleTransactions() {

        List<Transaction> list = new ArrayList<>();

        String sql = """
                SELECT * FROM transactions
                WHERE status='SUCCESS'
                AND batch_id IS NULL
                """;

        try (
                Connection connection = ConnectionPool.getDataSource().getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                list.add(mapTransaction(rs));
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return list;
    }

    @Override
    public void updateBatchId(String txnId, String batchId) {

        String sql = "UPDATE transactions SET batch_id=? WHERE txn_id=?";

        try (
                Connection connection = ConnectionPool.getDataSource().getConnection();
                PreparedStatement ps = connection.prepareStatement(sql)
        ) {

            ps.setString(1, batchId);
            ps.setString(2, txnId);

            ps.executeUpdate();

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Transaction> getTransactionsByBatchId(String batchId) {

        List<Transaction> list = new ArrayList<>();

        String sql = "SELECT * FROM transactions WHERE batch_id=?";

        try (
                Connection connection = ConnectionPool.getDataSource().getConnection();
                PreparedStatement ps = connection.prepareStatement(sql)
        ) {

            ps.setString(1, batchId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {

                list.add(mapTransaction(rs));
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return list;
    }

    @Override
    public List<Transaction> getAllTransactions() {

        List<Transaction> list = new ArrayList<>();

        String sql = "SELECT * FROM transactions";

        try (
                Connection connection = ConnectionPool.getDataSource().getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                list.add(mapTransaction(rs));
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return list;
    }

    private Transaction mapTransaction(ResultSet rs) throws SQLException {

        return new Transaction(
                rs.getString("txn_id"),
                Channel.valueOf(rs.getString("channel")),
                rs.getBigDecimal("amount"),
                rs.getTimestamp("txn_time").toInstant(),
                DrCr.valueOf(rs.getString("dr_cr")),
                Status.valueOf(rs.getString("status")),
                rs.getString("batch_id"),
                rs.getString("from_bank"),
                rs.getString("to_bank")
        );
    }
    @Override
    public Map<String,List<Transaction>> getTransactionsGroupedByBatch(){

        Map<String,List<Transaction>> map = new HashMap<>();

        String sql = "SELECT * FROM transactions WHERE batch_id IS NOT NULL";

        try(
            Connection con = ConnectionPool.getDataSource().getConnection();
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ){

            while(rs.next()){

                Transaction txn = mapTransaction(rs);

                map
                .computeIfAbsent(txn.getBatchId(),k->new ArrayList<>())
                .add(txn);
            }

        }catch(Exception e){
            throw new RuntimeException(e);
        }

        return map;
    }
}