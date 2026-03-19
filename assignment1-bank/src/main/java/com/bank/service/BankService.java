package com.bank.service;

import com.bank.model.*;
import com.bank.util.StatementGenerator;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Thread-safe orchestrator for all bank operations.
 *
 * <h3>Concurrency Strategy</h3>
 * <ul>
 *   <li>Accounts are stored in a {@link ConcurrentHashMap} for safe
 *       concurrent lookup and insertion.</li>
 *   <li>Each {@link Account} owns a {@link ReentrantLock}.  Every operation
 *       that reads or mutates account state acquires the account's lock
 *       first.</li>
 *   <li>For <b>transfers</b> (two-account operations), locks are acquired
 *       in <b>account-number order</b> (ascending) to prevent deadlocks.
 *       This is the canonical ordered-lock strategy.</li>
 * </ul>
 *
 * <h3>ACID Semantics for Transfers</h3>
 * <ul>
 *   <li><b>Atomicity</b> — if the credit side of a transfer fails, the
 *       debit is rolled back.  Both sides either succeed or neither does.</li>
 *   <li><b>Consistency</b> — all business rules (min balance, withdrawal
 *       limits, fees) are validated before any mutation.</li>
 *   <li><b>Isolation</b> — per-account locks prevent interleaved reads/writes
 *       from concurrent threads.</li>
 *   <li><b>Durability</b> — in-memory only (no persistent store), but the
 *       pattern is ready for database-backed implementations.</li>
 * </ul>
 *
 * <p>Delegates validation to {@link TransactionValidator}, fee computation to
 * {@link FeeCalculator}, interest to {@link InterestCalculator}, and
 * statement formatting to {@link StatementGenerator}.</p>
 */
public class BankService {

    private static final Logger LOGGER = Logger.getLogger(BankService.class.getName());

    private final String bankName;
    private final Map<String, Account> accounts;
    private final TransactionValidator validator;
    private final FeeCalculator feeCalculator;
    private final InterestCalculator interestCalculator;
    private final StatementGenerator statementGenerator;

    public BankService(String bankName) {
        this.bankName = bankName;
        this.accounts = new ConcurrentHashMap<>();
        this.validator = new TransactionValidator();
        this.feeCalculator = new FeeCalculator();
        this.interestCalculator = new InterestCalculator();
        this.statementGenerator = new StatementGenerator();
    }

    // ══════════════════════════════════════════════════════════════════════
    //  Account Lifecycle
    // ══════════════════════════════════════════════════════════════════════

    /**
     * Opens a new account and records the initial deposit as a transaction.
     *
     * <p>Thread-safe: account creation uses {@code AtomicInteger} for unique
     * numbers, and insertion into the map is via {@link ConcurrentHashMap#put}.</p>
     *
     * @throws IllegalArgumentException if initialDeposit is negative or a
     *         savings account doesn't meet the minimum balance
     */
    public Account openAccount(String customerName, AccountType type, double initialDeposit) {
        if (initialDeposit < 0) {
            String msg = "Initial deposit cannot be negative.";
            LOGGER.warning(msg);
            throw new IllegalArgumentException(msg);
        }
        if (type == AccountType.SAVINGS && initialDeposit < 100.00) {
            String msg = String.format("Savings accounts require minimum $100.00 initial deposit. Received $%.2f.", initialDeposit);
            LOGGER.warning(msg);
            throw new IllegalArgumentException(msg);
        }

        Account account = new Account(customerName, type, initialDeposit);
        accounts.put(account.getAccountNumber(), account);

        // Record the opening deposit (no lock needed — account is not yet
        // visible to other threads since we just created it)
        if (initialDeposit > 0) {
            Transaction txn = new Transaction(
                    TransactionType.DEPOSIT, initialDeposit,
                    0.0, initialDeposit,
                    TransactionStatus.SUCCESS, "Initial deposit on account opening");
            account.addTransaction(txn);
            account.incrementMonthlyTransactionCount();
        }

        LOGGER.info(String.format("Opened %s account #%s for %s with $%.2f",
                type, account.getAccountNumber(), customerName, initialDeposit));
        return account;
    }

    /**
     * Closes an account.  Only succeeds if balance is exactly zero.
     *
     * <p>The account lock is held for the duration of the check-and-close
     * to prevent a concurrent deposit from racing with the close.</p>
     */
    public boolean closeAccount(String accountNumber) {
        Account acct = getAccountOrThrow(accountNumber);
        acct.getLock().lock();
        try {
            if (acct.getBalance() != 0) {
                LOGGER.warning(String.format("Cannot close #%s: balance is $%.2f (must be $0.00)",
                        accountNumber, acct.getBalance()));
                return false;
            }
            acct.setOpen(false);
            LOGGER.info(String.format("Closed account #%s", accountNumber));
            return true;
        } finally {
            acct.getLock().unlock();
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    //  Core Transactions (thread-safe, per-account locking)
    // ══════════════════════════════════════════════════════════════════════

    /**
     * Deposits funds into an account.
     *
     * <p>Acquires the account lock → validates → calculates fee →
     * mutates balance → records transaction → releases lock.</p>
     */
    public Transaction deposit(String accountNumber, double amount) {
        Account acct = getAccountOrThrow(accountNumber);
        acct.getLock().lock();
        try {
            // Validate
            String error = validator.validateDeposit(acct, amount);
            if (error != null) {
                LOGGER.warning(String.format("Deposit FAILED for #%s: %s", accountNumber, error));
                return recordFailed(acct, TransactionType.DEPOSIT, amount, error);
            }

            // Calculate fee & execute
            double fee = feeCalculator.calculateFee(acct);
            double balanceBefore = acct.getBalance();
            double newBalance = balanceBefore + amount - fee;
            acct.setBalance(newBalance);

            String reason = "Deposit successful";
            if (fee > 0) {
                reason += String.format(" (transaction fee of $%.2f applied)", fee);
            }

            Transaction txn = new Transaction(
                    TransactionType.DEPOSIT, amount, balanceBefore, newBalance,
                    TransactionStatus.SUCCESS, reason);
            acct.addTransaction(txn);
            acct.incrementMonthlyTransactionCount();

            LOGGER.info(String.format("Deposited $%.2f into #%s (balance: $%.2f)%s",
                    amount, accountNumber, newBalance,
                    fee > 0 ? String.format(" [fee $%.2f]", fee) : ""));
            return txn;
        } finally {
            acct.getLock().unlock();
        }
    }

    /**
     * Withdraws funds from an account, enforcing all account-type rules.
     *
     * <p>Acquires the account lock → validates (limits, min balance,
     * sufficient funds) → calculates fee → mutates → records → releases.</p>
     */
    public Transaction withdraw(String accountNumber, double amount) {
        Account acct = getAccountOrThrow(accountNumber);
        acct.getLock().lock();
        try {
            double fee = feeCalculator.calculateFee(acct);
            double totalDebit = amount + fee;

            // Validate
            String error = validator.validateWithdrawal(acct, amount, totalDebit);
            if (error != null) {
                LOGGER.warning(String.format("Withdrawal FAILED for #%s: %s", accountNumber, error));
                return recordFailed(acct, TransactionType.WITHDRAWAL, amount, error);
            }

            // Execute
            double balanceBefore = acct.getBalance();
            double newBalance = balanceBefore - totalDebit;
            acct.setBalance(newBalance);
            acct.incrementMonthlyTransactionCount();
            if (acct.getAccountType() == AccountType.SAVINGS) {
                acct.incrementMonthlyWithdrawalCount();
            }

            String reason = "Withdrawal successful";
            if (fee > 0) {
                reason += String.format(" (transaction fee of $%.2f applied)", fee);
            }

            Transaction txn = new Transaction(
                    TransactionType.WITHDRAWAL, amount, balanceBefore, newBalance,
                    TransactionStatus.SUCCESS, reason);
            acct.addTransaction(txn);

            LOGGER.info(String.format("Withdrew $%.2f from #%s (balance: $%.2f)%s",
                    amount, accountNumber, newBalance,
                    fee > 0 ? String.format(" [fee $%.2f]", fee) : ""));
            return txn;
        } finally {
            acct.getLock().unlock();
        }
    }

    /**
     * Transfers funds between two accounts with <b>ACID guarantees</b>.
     *
     * <h4>Deadlock Prevention</h4>
     * <p>When a transfer involves two accounts, we always acquire locks in
     * ascending account-number order.  This total ordering guarantees no
     * circular-wait can occur, even if two threads attempt transfers in
     * opposite directions (A→B and B→A) simultaneously.</p>
     *
     * <h4>Atomicity / Rollback</h4>
     * <p>If any step after the source debit fails (e.g., a runtime
     * exception during the credit), we roll back the source account to
     * its pre-transfer state before re-throwing.  Both sides either
     * succeed or neither does.</p>
     *
     * @return an array of [fromTxn, toTxn]. toTxn is null if the transfer failed.
     */
    public Transaction[] transfer(String fromAccountNum, String toAccountNum, double amount) {
        Account from = getAccountOrThrow(fromAccountNum);
        Account to = getAccountOrThrow(toAccountNum);

        // ── Acquire locks in account-number order to prevent deadlocks ──
        Account first, second;
        if (from.getAccountNumber().compareTo(to.getAccountNumber()) < 0) {
            first = from;
            second = to;
        } else {
            first = to;
            second = from;
        }

        first.getLock().lock();
        second.getLock().lock();
        try {
            double fee = feeCalculator.calculateFee(from);
            double totalDebit = amount + fee;

            // ── Validation (Consistency) ────────────────────────────────
            String error = validator.validateTransfer(from, to, amount, totalDebit);
            if (error != null) {
                LOGGER.warning(String.format("Transfer FAILED from #%s to #%s: %s", fromAccountNum, toAccountNum, error));
                return new Transaction[]{
                        recordFailed(from, TransactionType.TRANSFER, amount, error), null
                    };
            }

            // ── Snapshot for rollback (Atomicity) ───────────────────────
            double fromBalanceBefore = from.getBalance();
            int fromTxnCountBefore = from.getMonthlyTransactionCount();
            int fromWithdrawalCountBefore = from.getMonthlyWithdrawalCount();

            // ── Phase 1: Debit source ───────────────────────────────────
            from.setBalance(fromBalanceBefore - totalDebit);
            from.incrementMonthlyTransactionCount();
            if (from.getAccountType() == AccountType.SAVINGS) {
                from.incrementMonthlyWithdrawalCount();
            }

            try {
                // ── Phase 2: Credit destination ─────────────────────────
                double toBalanceBefore = to.getBalance();
                to.setBalance(toBalanceBefore + amount);
                to.incrementMonthlyTransactionCount();

                // ── Phase 3: Record both transactions ───────────────────
                String fromReason = String.format("Transfer to #%s", toAccountNum);
                if (fee > 0) {
                    fromReason += String.format(" (fee $%.2f)", fee);
                }
                Transaction fromTxn = new Transaction(
                        TransactionType.TRANSFER, amount, fromBalanceBefore,
                        from.getBalance(), TransactionStatus.SUCCESS, fromReason);
                from.addTransaction(fromTxn);

                Transaction toTxn = new Transaction(
                        TransactionType.TRANSFER, amount, toBalanceBefore,
                        to.getBalance(), TransactionStatus.SUCCESS,
                        String.format("Transfer from #%s", fromAccountNum));
                to.addTransaction(toTxn);

                LOGGER.info(String.format("Transferred $%.2f from #%s -> #%s%s",
                        amount, fromAccountNum, toAccountNum,
                        fee > 0 ? String.format(" [fee $%.2f]", fee) : ""));
                return new Transaction[]{fromTxn, toTxn};

            } catch (Exception e) {
                // ── ROLLBACK: restore source account to pre-transfer state ──
                from.setBalance(fromBalanceBefore);
                // Counter rollback via reset + re-increment to snapshot values
                // (since Account doesn't expose decrement methods by design)
                from.resetMonthlyCounters();
                for (int i = 0; i < fromTxnCountBefore; i++) {
                    from.incrementMonthlyTransactionCount();
                }
                for (int i = 0; i < fromWithdrawalCountBefore; i++) {
                    from.incrementMonthlyWithdrawalCount();
                }

                LOGGER.log(Level.SEVERE, String.format("Transfer ROLLED BACK from #%s -> #%s", fromAccountNum, toAccountNum), e);
                throw new RuntimeException("Transfer failed, rolled back source account.", e);
            }

        } finally {
            // ── Always release both locks, in reverse acquisition order ──
            second.getLock().unlock();
            first.getLock().unlock();
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    //  Queries
    // ══════════════════════════════════════════════════════════════════════

    /**
     * Returns transactions for an account, optionally filtered by date range.
     *
     * <p>Acquires the account lock to get a consistent snapshot of the
     * transaction history.</p>
     */
    public List<Transaction> getTransactionHistory(String accountNumber,
                                                    LocalDateTime startDate,
                                                    LocalDateTime endDate) {
        Account acct = getAccountOrThrow(accountNumber);
        acct.getLock().lock();
        try {
            return acct.getTransactionHistory().stream()
                    .filter(t -> startDate == null || !t.getTimestamp().isBefore(startDate))
                    .filter(t -> endDate == null || !t.getTimestamp().isAfter(endDate))
                    .collect(Collectors.toList());
        } finally {
            acct.getLock().unlock();
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    //  Monthly Operations
    // ══════════════════════════════════════════════════════════════════════

    /**
     * Applies 2% monthly interest to all open savings accounts.
     *
     * <p>Each account is locked individually during its interest calculation
     * and credit.</p>
     */
    public void applyMonthlyInterest() {
        LOGGER.info("Applying monthly interest to all savings accounts...");
        for (Account acct : accounts.values()) {
            if (acct.isOpen() && acct.getAccountType() == AccountType.SAVINGS) {
                acct.getLock().lock();
                try {
                    double interest = interestCalculator.calculateInterest(acct);
                    double balanceBefore = acct.getBalance();
                    acct.setBalance(balanceBefore + interest);

                    Transaction txn = new Transaction(
                            TransactionType.DEPOSIT, interest, balanceBefore,
                            acct.getBalance(), TransactionStatus.SUCCESS,
                            "Monthly interest credit");
                    acct.addTransaction(txn);
                    acct.incrementMonthlyTransactionCount();

                    LOGGER.info(String.format("Applied $%.2f interest to #%s (new balance: $%.2f)",
                            interest, acct.getAccountNumber(), acct.getBalance()));
                } finally {
                    acct.getLock().unlock();
                }
            }
        }
        LOGGER.info("Monthly interest application complete.");
    }

    /**
     * Resets per-month transaction and withdrawal counters for all accounts.
     *
     * <p>Each account is locked individually during its counter reset.</p>
     */
    public void resetMonthlyCounters() {
        for (Account acct : accounts.values()) {
            acct.getLock().lock();
            try {
                acct.resetMonthlyCounters();
            } finally {
                acct.getLock().unlock();
            }
        }
        LOGGER.info("Monthly transaction counters reset.");
    }

    // ══════════════════════════════════════════════════════════════════════
    //  Statements
    // ══════════════════════════════════════════════════════════════════════

    /**
     * Generates a formatted monthly statement for the given account.
     *
     * <p>Acquires the account lock for a consistent snapshot.</p>
     */
    public String generateMonthlyStatement(String accountNumber) {
        Account acct = getAccountOrThrow(accountNumber);
        acct.getLock().lock();
        try {
            return statementGenerator.generate(acct, bankName);
        } finally {
            acct.getLock().unlock();
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    //  Helpers
    // ══════════════════════════════════════════════════════════════════════

    public Account getAccount(String accountNumber) {
        return accounts.get(accountNumber);
    }

    private Account getAccountOrThrow(String accountNumber) {
        Account acct = accounts.get(accountNumber);
        if (acct == null) {
            String msg = "Account " + accountNumber + " does not exist.";
            LOGGER.warning(msg);
            throw new IllegalArgumentException(msg);
        }
        return acct;
    }

    /**
     * Records a FAILED transaction on the account.
     * <p>Caller must already hold the account lock.</p>
     */
    private Transaction recordFailed(Account account, TransactionType type,
                                      double amount, String reason) {
        Transaction txn = new Transaction(type, amount,
                account.getBalance(), account.getBalance(),
                TransactionStatus.FAILED, reason);
        account.addTransaction(txn);
        account.incrementMonthlyTransactionCount();
        return txn;
    }
}
