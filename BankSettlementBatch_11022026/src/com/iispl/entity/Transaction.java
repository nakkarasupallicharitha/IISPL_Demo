package com.iispl.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public final class Transaction {

    private final String txnId;
    private final Channel channel;
    private final BigDecimal amount;
    private final Instant txnTime;
    private final DrCr drCr;
    private final Status status;
    private final String fromBank;
    private final String toBank;
    private final String batchId;

    public Transaction(
            String txnId,
            Channel channel,
            BigDecimal amount,
            Instant txnTime,
            DrCr drCr,
            Status status,
            String batchId,
            String fromBank,
            String toBank
    ) {

        this.txnId = requireNonBlank(txnId, "txnId");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.amount = requireNonNullAmount(amount, "amount");
        this.txnTime = Objects.requireNonNull(txnTime, "txnTime");
        this.drCr = Objects.requireNonNull(drCr, "drCr");
        this.status = Objects.requireNonNull(status, "status");
        this.batchId = batchId;
        this.fromBank = fromBank;
        this.toBank = toBank;
    }

    public String getFromBank() {
        return fromBank;
    }

    public String getToBank() {
        return toBank;
    }

    public String getTxnId() {
        return txnId;
    }

    public Channel getChannel() {
        return channel;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Instant getTxnTime() {
        return txnTime;
    }

    public DrCr getDrCr() {
        return drCr;
    }

    public Status getStatus() {
        return status;
    }

    public String getBatchId() {
        return batchId;
    }

    // Validation Methods

    private static String requireNonBlank(String s, String field) {

        if (s == null || s.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " must be non-blank");
        }

        return s.trim();
    }

    private static BigDecimal requireNonNullAmount(BigDecimal v, String field) {

        Objects.requireNonNull(v, field);

        if (v.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be > 0");
        }

        return v;
    }

    @Override
    public boolean equals(Object o) {

        if (this == o) return true;

        if (!(o instanceof Transaction that)) return false;

        return txnId.equals(that.txnId)
                && channel == that.channel
                && amount.compareTo(that.amount) == 0
                && txnTime.equals(that.txnTime)
                && drCr == that.drCr
                && status == that.status;
    }

    @Override
    public int hashCode() {

        return Objects.hash(
                txnId,
                channel,
                amount.stripTrailingZeros(),
                txnTime,
                drCr,
                status
        );
    }

    @Override
    public String toString() {

        return "Transaction{" +
                "txnId='" + txnId + '\'' +
                ", channel=" + channel +
                ", amount=" + amount +
                ", txnTime=" + txnTime +
                ", drCr=" + drCr +
                ", status=" + status +
                '}';
    }

    // ENUMS

    public enum Channel {
        UPI, NEFT, IMPS, RTGS, CARD
    }

    public enum DrCr {
        DR, CR
    }

    public enum Status {
        PENDING, SUCCESS, FAILED, REVERSED
    }
    public enum BatchStatus {

        OPEN,
        PROCESSING,
        SETTLED
    }
}