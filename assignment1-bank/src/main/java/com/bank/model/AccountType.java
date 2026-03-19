package com.bank.model;

/**
 * Enum representing the supported bank account types.
 *
 * <p>Each type carries its own business-rule constants, making it the
 * <b>single source of truth</b> for account-level configuration.
 * This enables the Open/Closed Principle: adding a new account type
 * (e.g., MONEY_MARKET) only requires a new enum constant — no changes
 * to validators, fee calculators, or interest calculators.</p>
 *
 * <h3>Business Rules</h3>
 * <table>
 *   <tr><th></th><th>CHECKING</th><th>SAVINGS</th></tr>
 *   <tr><td>Min Balance</td><td>$0.00</td><td>$100.00</td></tr>
 *   <tr><td>Max Withdrawals/mo</td><td>Unlimited</td><td>5</td></tr>
 *   <tr><td>Free Txns/mo</td><td>10</td><td>Unlimited</td></tr>
 *   <tr><td>Txn Fee</td><td>$2.50</td><td>$0.00</td></tr>
 *   <tr><td>Monthly Interest</td><td>0%</td><td>2%</td></tr>
 * </table>
 */
public enum AccountType {

    CHECKING(0.00, Integer.MAX_VALUE, 10, 2.50, 0.0),
    SAVINGS(100.00, 5, Integer.MAX_VALUE, 0.0, 0.02);

    private final double minimumBalance;
    private final int maxMonthlyWithdrawals;
    private final int freeTransactionLimit;
    private final double transactionFee;
    private final double monthlyInterestRate;

    AccountType(double minimumBalance, int maxMonthlyWithdrawals,
                int freeTransactionLimit, double transactionFee,
                double monthlyInterestRate) {
        this.minimumBalance = minimumBalance;
        this.maxMonthlyWithdrawals = maxMonthlyWithdrawals;
        this.freeTransactionLimit = freeTransactionLimit;
        this.transactionFee = transactionFee;
        this.monthlyInterestRate = monthlyInterestRate;
    }

    public double getMinimumBalance()        { return minimumBalance; }
    public int getMaxMonthlyWithdrawals()    { return maxMonthlyWithdrawals; }
    public int getFreeTransactionLimit()     { return freeTransactionLimit; }
    public double getTransactionFee()        { return transactionFee; }
    public double getMonthlyInterestRate()   { return monthlyInterestRate; }

    /**
     * @return true if this account type earns monthly interest
     */
    public boolean earnsInterest() {
        return monthlyInterestRate > 0;
    }

    /**
     * @return true if this account type has a per-transaction fee
     */
    public boolean hasFees() {
        return transactionFee > 0;
    }
}
