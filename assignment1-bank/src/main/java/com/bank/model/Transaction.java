package com.bank.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable record of a single bank transaction.
 *
 * <p>Every deposit, withdrawal, or transfer (successful or failed) creates
 * a {@code Transaction} instance that is appended to the account's history.
 * Fields are set at construction time and never modified.</p>
 *
 * <p>Identity is based on {@code transactionId} (UUID).</p>
 */
public class Transaction {

    private final String transactionId;
    private final LocalDateTime timestamp;
    private final TransactionType type;
    private final double amount;
    private final double balanceBefore;
    private final double balanceAfter;
    private final TransactionStatus status;
    private final String reason;

    /**
     * Constructs a new Transaction with an auto-generated UUID and current timestamp.
     *
     * @param type          the transaction type (DEPOSIT, WITHDRAWAL, TRANSFER)
     * @param amount        the monetary amount
     * @param balanceBefore account balance before this transaction
     * @param balanceAfter  account balance after this transaction
     * @param status        SUCCESS or FAILED
     * @param reason        human-readable explanation or failure reason
     */
    public Transaction(TransactionType type, double amount, double balanceBefore,
                       double balanceAfter, TransactionStatus status, String reason) {
        this.transactionId = UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
        this.type = Objects.requireNonNull(type, "TransactionType cannot be null");
        this.amount = amount;
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
        this.status = Objects.requireNonNull(status, "TransactionStatus cannot be null");
        this.reason = (reason != null) ? reason : "";
    }

    // ── Getters (immutable — no setters) ─────────────────────────────────

    public String getTransactionId()    { return transactionId; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public TransactionType getType()    { return type; }
    public double getAmount()           { return amount; }
    public double getBalanceBefore()    { return balanceBefore; }
    public double getBalanceAfter()     { return balanceAfter; }
    public TransactionStatus getStatus(){ return status; }
    public String getReason()           { return reason; }

    // ── Identity ─────────────────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Transaction)) return false;
        return transactionId.equals(((Transaction) o).transactionId);
    }

    @Override
    public int hashCode() {
        return transactionId.hashCode();
    }

    @Override
    public String toString() {
        return String.format("Transaction{id=%s, type=%s, amount=$%.2f, "
                        + "before=$%.2f, after=$%.2f, status=%s, reason='%s'}",
                transactionId.substring(0, 8), type, amount,
                balanceBefore, balanceAfter, status, reason);
    }
}
