package com.bank;

import com.bank.model.Account;
import com.bank.model.AccountType;
import com.bank.model.Transaction;
import com.bank.service.BankService;

/**
 * Assignment 1 — Bank Account System Demo
 *
 * Creates 4+ accounts (CHECKING & SAVINGS) and executes 20+ transactions
 * including deposits, withdrawals, transfers, and deliberate failure cases.
 */
public class BankApp {

    public static void main(String[] args) {
        BankService bank = new BankService("Java National Bank");

        // ── 1. Open Accounts ─────────────────────────────────────────────
        printHeader("OPENING ACCOUNTS");

        Account aliceChk  = bank.openAccount("Alice Johnson", AccountType.CHECKING, 500.00);
        Account bobSav    = bank.openAccount("Bob Smith",     AccountType.SAVINGS,  1000.00);
        Account carolChk  = bank.openAccount("Carol Davis",   AccountType.CHECKING, 250.00);
        Account daveSav   = bank.openAccount("Dave Wilson",   AccountType.SAVINGS,  500.00);
        Account eveChk    = bank.openAccount("Eve Martinez",  AccountType.CHECKING, 0.00);

        // ── 2. Deposits ──────────────────────────────────────────────────
        printHeader("DEPOSITS");

        bank.deposit(aliceChk.getAccountNumber(), 200.00);   // Txn 1
        bank.deposit(bobSav.getAccountNumber(),   500.00);   // Txn 2
        bank.deposit(carolChk.getAccountNumber(), 150.00);   // Txn 3
        bank.deposit(eveChk.getAccountNumber(),  1000.00);   // Txn 4

        // ── 3. Withdrawals ───────────────────────────────────────────────
        printHeader("WITHDRAWALS");

        bank.withdraw(aliceChk.getAccountNumber(), 100.00);  // Txn 5
        bank.withdraw(bobSav.getAccountNumber(),   200.00);  // Txn 6
        bank.withdraw(carolChk.getAccountNumber(),  50.00);  // Txn 7

        // ── 4. Transfers ─────────────────────────────────────────────────
        printHeader("TRANSFERS");

        bank.transfer(aliceChk.getAccountNumber(), bobSav.getAccountNumber(),  150.00);  // Txn 8-9
        bank.transfer(daveSav.getAccountNumber(),  carolChk.getAccountNumber(), 100.00); // Txn 10-11
        bank.transfer(eveChk.getAccountNumber(),   aliceChk.getAccountNumber(), 300.00); // Txn 12-13

        // ── 5. Failed transactions (edge cases) ──────────────────────────
        printHeader("FAILED TRANSACTIONS (Edge Cases)");

        // 5a. Insufficient funds
        bank.withdraw(carolChk.getAccountNumber(), 999999.00);  // Txn 14 FAIL

        // 5b. Savings minimum balance violation
        bank.withdraw(bobSav.getAccountNumber(), 1200.00);      // Txn 15 FAIL

        // 5c. Negative deposit
        bank.deposit(aliceChk.getAccountNumber(), -50.00);       // Txn 16 FAIL

        // 5d. Transfer with insufficient funds
        bank.transfer(carolChk.getAccountNumber(), eveChk.getAccountNumber(), 50000.00); // Txn 17 FAIL

        // 5e. Savings withdrawal limit (exhaust 5-withdrawal cap)
        System.out.println("\n  -- Exhausting Dave's savings withdrawal limit --");
        bank.withdraw(daveSav.getAccountNumber(), 10.00);  // withdrawal 1
        bank.withdraw(daveSav.getAccountNumber(), 10.00);  // withdrawal 2
        bank.withdraw(daveSav.getAccountNumber(), 10.00);  // withdrawal 3
        bank.withdraw(daveSav.getAccountNumber(), 10.00);  // withdrawal 4 (has 1 from transfer)
        bank.withdraw(daveSav.getAccountNumber(), 10.00);  // FAIL — limit reached

        // ── 6. Checking fee demonstration ────────────────────────────────
        printHeader("CHECKING FEE DEMONSTRATION (Alice)");

        // Alice already has several transactions. Push past 10 total.
        for (int i = 0; i < 6; i++) {
            bank.deposit(aliceChk.getAccountNumber(), 10.00);
        }
        // These should show the $2.50 fee being applied
        bank.deposit(aliceChk.getAccountNumber(), 10.00);
        bank.deposit(aliceChk.getAccountNumber(), 10.00);

        // ── 7. Apply monthly interest ────────────────────────────────────
        printHeader("MONTHLY INTEREST");

        bank.applyMonthlyInterest();

        // ── 8. Close account attempts ────────────────────────────────────
        printHeader("ACCOUNT CLOSURE ATTEMPTS");

        // Fail: non-zero balance
        bank.closeAccount(aliceChk.getAccountNumber());

        // Succeed: withdraw everything from Eve, then close
        System.out.println("  -- Withdrawing all of Eve's balance to close --");
        Account eve = bank.getAccount(eveChk.getAccountNumber());
        bank.withdraw(eveChk.getAccountNumber(), eve.getBalance());
        bank.closeAccount(eveChk.getAccountNumber());

        // ── 9. Monthly statements ────────────────────────────────────────
        printHeader("MONTHLY STATEMENTS");

        System.out.println(bank.generateMonthlyStatement(aliceChk.getAccountNumber()));
        System.out.println(bank.generateMonthlyStatement(bobSav.getAccountNumber()));
        System.out.println(bank.generateMonthlyStatement(daveSav.getAccountNumber()));

        // ── 10. Transaction history query ────────────────────────────────
        printHeader("TRANSACTION HISTORY QUERY — Bob's Savings");

        for (Transaction txn : bank.getTransactionHistory(bobSav.getAccountNumber(), null, null)) {
            System.out.println("  " + txn);
        }
        System.out.println();
    }

    private static void printHeader(String title) {
        String sep = "=".repeat(72);
        System.out.println("\n" + sep);
        System.out.println("  " + title);
        System.out.println(sep);
    }
}
