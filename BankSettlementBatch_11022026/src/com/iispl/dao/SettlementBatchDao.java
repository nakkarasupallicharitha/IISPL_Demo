package com.iispl.dao;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
public interface SettlementBatchDao {

    void createBatch(String batchId, String bankName, LocalDateTime batchTime);

    List<String> getAllBatchIds();
    Map<String, Timestamp> getAllBatchesWithDate();
}