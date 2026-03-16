package com.iispl.daoimpl;

import com.iispl.dao.SettlementBatchDao;
import com.iispl.connectionpool.ConnectionPool;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class SettlementBatchDaoImpl implements SettlementBatchDao {

    @Override
    public void createBatch(String batchId, String bankName, LocalDateTime batchTime) {

        String sql = """
                INSERT INTO settlement_batch
                (batch_id, bank_name, batch_date)
                VALUES (?,?,?)
                """;

        try (
                Connection connection = ConnectionPool.getDataSource().getConnection();
                PreparedStatement ps = connection.prepareStatement(sql)
        ) {

            ps.setString(1, batchId);
            ps.setString(2, bankName);
            ps.setTimestamp(3, Timestamp.valueOf(batchTime));

            ps.executeUpdate();

        } catch (Exception e) {
            throw new RuntimeException("Error creating settlement batch", e);
        }
    }

    @Override
    public List<String> getAllBatchIds() {

        List<String> batches = new ArrayList<>();

        String sql = "SELECT batch_id FROM settlement_batch ORDER BY batch_date";

        try (
                Connection connection = ConnectionPool.getDataSource().getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                batches.add(rs.getString("batch_id"));
            }

        } catch (Exception e) {
            throw new RuntimeException("Error fetching batches", e);
        }

        return batches;
    }
    @Override
    public Map<String, Timestamp> getAllBatchesWithDate() {

        Map<String, Timestamp> batches = new LinkedHashMap<>();

        String sql = "SELECT batch_id, batch_date FROM settlement_batch ORDER BY batch_date";

        try (
            Connection connection = ConnectionPool.getDataSource().getConnection();
            PreparedStatement ps = connection.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                batches.put(
                    rs.getString("batch_id"),
                    rs.getTimestamp("batch_date")
                );
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return batches;
    }
}