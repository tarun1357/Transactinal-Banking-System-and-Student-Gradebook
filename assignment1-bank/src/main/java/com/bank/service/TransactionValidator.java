package com.bank.service;

import com.bank.model.Account;
import com.bank.model.AccountType;

/**
 * Single-responsibility: validates business rules before a transaction
 * is executed.
 *
 * <p>All account-type-specific thresholds (min balance, max withdrawals)
 * are read from the {@link AccountType} enum — no hardcoded constants.</p>
 *
 * <p>Returns a human-readable error message if the transaction should be
 * rejected, or {@code null} if the transaction is valid.</p>
 */
public class TransactionValidator {

    // ── Deposit ──────────────────────────────────────────────────────────

    /**
     * Validates a deposit operation.
     *
     * @return error message, or null if valid
     */
    public String validateDeposit(Account account, double amount) {
        if (!account.isOpen()) {
            return "Account is closed.";
        }
        if (amount <= 0) {
            return "Deposit amount must be positive.";
        }
        return null;
    }

    // ── Withdrawal ───────────────────────────────────────────────────────

    /**
     * Validates a withdrawal operation, enforcing all account-type rules.
     *
     * <p>Rules applied (in order):</p>
     * <ol>
     *   <li>Account must be open</li>
     *   <li>Amount must be positive</li>
     *   <li>Monthly withdrawal count must not exceed the type's limit</li>
     *   <li>Resulting balance must not drop below the type's minimum</li>
     *   <li>Sufficient funds to cover amount + fee</li>
     * </ol>
     *
     * @param totalDebit the amount + any applicable fee
     * @return error message, or null if valid
     */
    public String validateWithdrawal(Account account, double amount, double totalDebit) {
        if (!account.isOpen()) {
            return "Account is closed.";
        }
        if (amount <= 0) {
            return "Withdrawal amount must be positive.";
        }

        AccountType type = account.getAccountType();

        // Withdrawal count limit (e.g. SAVINGS max 5/month)
        if (account.getMonthlyWithdrawalCount() >= type.getMaxMonthlyWithdrawals()) {
            return String.format("Savings withdrawal limit reached (%d/month).",
                    type.getMaxMonthlyWithdrawals());
        }

        // Minimum balance check (e.g. SAVINGS $100 minimum)
        double minimumBalance = type.getMinimumBalance();
        if (minimumBalance > 0 && account.getBalance() - totalDebit < minimumBalance) {
            return String.format(
                    "Withdrawal of $%.2f would bring balance below minimum $%.2f.",
                    amount, minimumBalance);
        }

        // Insufficient funds
        if (account.getBalance() - totalDebit < 0) {
            return String.format("Insufficient funds (available: $%.2f).", account.getBalance());
        }

        return null;
    }

    // ── Transfer ─────────────────────────────────────────────────────────

    /**
     * Validates the source side of a transfer.
     *
     * <p>Checks both accounts are open, then delegates to
     * {@link #validateWithdrawal} for the source account.  The redundant
     * isOpen/amount checks are intentional (defensive programming).</p>
     *
     * @return error message, or null if valid
     */
    public String validateTransfer(Account from, Account to,
                                    double amount, double totalDebit) {
        if (!from.isOpen()) {
            return "Source account is closed.";
        }
        if (!to.isOpen()) {
            return "Destination account is closed.";
        }
        if (amount <= 0) {
            return "Transfer amount must be positive.";
        }
        // Reuse withdrawal validation for source account rules
        return validateWithdrawal(from, amount, totalDebit);
    }
}
