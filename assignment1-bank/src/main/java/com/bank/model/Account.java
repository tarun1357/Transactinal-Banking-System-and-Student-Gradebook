package com.bank.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Represents a bank account with built-in thread safety.
 *
 * <p>Each account owns a {@link ReentrantLock} that the service layer
 * acquires before reading or mutating account state.  This provides
 * fine-grained, per-account concurrency rather than a single global lock,
 * allowing independent accounts to be operated on in parallel.</p>
 *
 * <p>Business-rule enforcement is NOT done here — that responsibility
 * belongs to the service layer ({@code TransactionValidator},
 * {@code FeeCalculator}, {@code BankService}).</p>
 *
 * <p>Identity is based on {@code accountNumber}.</p>
 */
public class Account {

    /** Thread-safe auto-incrementing account number generator. */
    private static final AtomicInteger NEXT_ACCOUNT_NUMBER = new AtomicInteger(1001);

    /** Per-account lock for thread safety. */
    private final ReentrantLock lock = new ReentrantLock();

    private final String accountNumber;
    private final String ownerName;
    private final AccountType accountType;
    private double balance;
    private final List<Transaction> transactionHistory;

    // Monthly counters — reset by BankService at month-end
    private int monthlyTransactionCount;
    private int monthlyWithdrawalCount;
    private boolean open;

    /**
     * Creates a new account with an auto-generated, globally unique
     * account number (thread-safe via AtomicInteger).
     *
     * @param ownerName      the account holder's name (must not be null/blank)
     * @param accountType    CHECKING or SAVINGS (must not be null)
     * @param initialBalance the opening balance (must be ≥ 0)
     * @throws IllegalArgumentException if any parameter is invalid
     */
    public Account(String ownerName, AccountType accountType, double initialBalance) {
        if (ownerName == null || ownerName.isBlank()) {
            throw new IllegalArgumentException("Owner name cannot be null or blank.");
        }
        Objects.requireNonNull(accountType, "AccountType cannot be null.");
        if (initialBalance < 0) {
            throw new IllegalArgumentException("Initial balance cannot be negative.");
        }

        this.accountNumber = String.valueOf(NEXT_ACCOUNT_NUMBER.getAndIncrement());
        this.ownerName = ownerName;
        this.accountType = accountType;
        this.balance = initialBalance;
        this.transactionHistory = new ArrayList<>();
        this.monthlyTransactionCount = 0;
        this.monthlyWithdrawalCount = 0;
        this.open = true;
    }

    // ── Lock access (used by BankService) ────────────────────────────────

    /**
     * Returns this account's lock.  The service layer must acquire this
     * lock before performing any balance mutations or counter updates.
     */
    public ReentrantLock getLock() { return lock; }

    // ── Mutators (called by BankService while holding the lock) ──────────

    public void setBalance(double balance)                    { this.balance = balance; }
    public void addTransaction(Transaction txn)               { this.transactionHistory.add(txn); }
    public void incrementMonthlyTransactionCount()            { this.monthlyTransactionCount++; }
    public void incrementMonthlyWithdrawalCount()             { this.monthlyWithdrawalCount++; }
    public void resetMonthlyCounters()                        { this.monthlyTransactionCount = 0; this.monthlyWithdrawalCount = 0; }
    public void setOpen(boolean open)                         { this.open = open; }

    // ── Getters ──────────────────────────────────────────────────────────

    public String getAccountNumber()          { return accountNumber; }
    public String getOwnerName()              { return ownerName; }
    public AccountType getAccountType()       { return accountType; }
    public double getBalance()                { return balance; }
    public int getMonthlyTransactionCount()   { return monthlyTransactionCount; }
    public int getMonthlyWithdrawalCount()    { return monthlyWithdrawalCount; }
    public boolean isOpen()                   { return open; }

    /** Returns an unmodifiable view of the transaction history. */
    public List<Transaction> getTransactionHistory() {
        return Collections.unmodifiableList(transactionHistory);
    }

    // ── Identity ─────────────────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Account)) return false;
        return accountNumber.equals(((Account) o).accountNumber);
    }

    @Override
    public int hashCode() {
        return accountNumber.hashCode();
    }

    @Override
    public String toString() {
        return String.format("Account{#%s, %s, owner='%s', balance=$%.2f, open=%b}",
                accountNumber, accountType, ownerName, balance, open);
    }
}
