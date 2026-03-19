package com.bank.service;

import com.bank.model.Account;
import com.bank.model.AccountType;

/**
 * Single-responsibility: computes monthly interest for savings accounts.
 *
 * <p>The interest rate is defined by the {@link AccountType} enum — this
 * class simply applies it, keeping business configuration centralized.</p>
 */
public class InterestCalculator {

    /**
     * Calculates the interest amount for the given account.
     *
     * @param account the account to compute interest for
     * @return interest amount rounded to 2 decimal places, or 0.0 if the
     *         account type doesn't earn interest
     */
    public double calculateInterest(Account account) {
        AccountType type = account.getAccountType();

        if (!type.earnsInterest()) {
            return 0.0;
        }

        return Math.round(account.getBalance() * type.getMonthlyInterestRate() * 100.0) / 100.0;
    }
}
