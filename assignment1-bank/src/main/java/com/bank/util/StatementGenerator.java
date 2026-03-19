package com.bank.util;

import com.bank.model.Account;
import com.bank.model.Transaction;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Single-responsibility: formats monthly account statements as plain text.
 */
public class StatementGenerator {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Generates a formatted monthly statement for the given account.
     *
     * @param account  the account to generate a statement for
     * @param bankName name of the bank (used in the header)
     * @return a multi-line formatted statement string
     */
    public String generate(Account account, String bankName) {
        StringBuilder sb = new StringBuilder();
        String sep = "=".repeat(72);
        String line = "-".repeat(72);

        sb.append(sep).append("\n");
        sb.append(String.format("  MONTHLY STATEMENT — %s%n", bankName));
        sb.append(sep).append("\n");
        sb.append(String.format("  Account #:   %s%n", account.getAccountNumber()));
        sb.append(String.format("  Owner:       %s%n", account.getOwnerName()));
        sb.append(String.format("  Type:        %s%n", account.getAccountType()));
        sb.append(String.format("  Status:      %s%n", account.isOpen() ? "OPEN" : "CLOSED"));
        sb.append(line).append("\n");
        sb.append(String.format("  %-22s %-12s %10s %10s %10s %-8s%n",
                "Date", "Type", "Amount", "Before", "After", "Status"));
        sb.append(line).append("\n");

        List<Transaction> history = account.getTransactionHistory();
        for (Transaction txn : history) {
            sb.append(String.format("  %-22s %-12s $%9.2f $%9.2f $%9.2f %-8s%n",
                    txn.getTimestamp().format(FMT),
                    txn.getType(),
                    txn.getAmount(),
                    txn.getBalanceBefore(),
                    txn.getBalanceAfter(),
                    txn.getStatus()));
            if (txn.getReason() != null && !txn.getReason().isEmpty()) {
                sb.append(String.format("    ↳ %s%n", txn.getReason()));
            }
        }

        sb.append(line).append("\n");
        sb.append(String.format("  Ending Balance: $%.2f%n", account.getBalance()));
        sb.append(sep).append("\n");

        return sb.toString();
    }
}
