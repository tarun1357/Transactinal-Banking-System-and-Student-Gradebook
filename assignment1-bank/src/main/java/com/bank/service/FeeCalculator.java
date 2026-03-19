package com.bank.service;

import com.bank.model.Account;
import com.bank.model.AccountType;

/**
 * Single-responsibility: computes transaction fees for checking accounts.
 *
 * <p>Fee rules are defined by the {@link AccountType} enum — this class
 * simply reads them, keeping business configuration centralized.</p>
 */
public class FeeCalculator {

    /**
     * Returns the fee that should be charged for the next transaction
     * on the given account.
     *
     * @param account the account to evaluate
     * @return the fee amount, or 0.0 if within the free quota or the
     *         account type doesn't charge fees
     */
    public double calculateFee(Account account) {
        AccountType type = account.getAccountType();

        if (!type.hasFees()) {
            return 0.0;
        }

        return account.getMonthlyTransactionCount() >= type.getFreeTransactionLimit()
                ? type.getTransactionFee()
                : 0.0;
    }
}
