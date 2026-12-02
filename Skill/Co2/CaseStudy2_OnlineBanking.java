import java.util.*;

/*
 * Case Study 2 (Co2 / M3): Online Banking System - Liskov Substitution Principle (LSP)
 * Covers:
 * Q1: Applying LSP to BankAccount hierarchy
 * Q2: Precondition/Postcondition rules (never strengthen pre, never weaken post)
 * Q3: 4 LSP violation signals (unexpected exception, empty method, extra precondition, instanceof)
 * Q4: Redesigned hierarchy (Savings, Current, FixedDeposit)
 * Q5: Substitutability test cases
 */

// --- Q3: BAD DESIGN (Demonstrates the 4 LSP Violation Signals) ---
class LegacyBankAccount {
    protected double balance;
    LegacyBankAccount(double balance) { this.balance = balance; }
    void withdraw(double amount) {
        if (amount <= 0 || amount > balance) throw new IllegalArgumentException("Invalid withdrawal");
        balance -= amount;
    }
}

class BrokenFixedDeposit extends LegacyBankAccount {
    BrokenFixedDeposit(double balance) { super(balance); }
    @Override
    void withdraw(double amount) {
        // Violation Signal 1: Unexpected exception not in parent contract
        throw new UnsupportedOperationException("Cannot withdraw from FD before maturity!");
    }
}

class BrokenSavingsAccount extends LegacyBankAccount {
    BrokenSavingsAccount(double balance) { super(balance); }
    @Override
    void withdraw(double amount) {
        // Violation Signal 3: Strengthened precondition (parent allowed balance >= amount, child demands 500 extra)
        if (balance - amount < 500) throw new IllegalStateException("Minimum 500 required!");
        super.withdraw(amount);
    }
}

// --- Q4: LSP-COMPLIANT REDESIGN ---
// Parent abstraction only promises what ALL accounts (including FixedDeposit) genuinely support
interface BankAccount {
    String accountId();
    double balance();
    void deposit(double amount);
}

// Segregated subtype for accounts that genuinely allow withdrawals
interface WithdrawableAccount extends BankAccount {
    void withdraw(double amount); // Postcondition: balance() decreases by amount
}

class SavingsAccount implements WithdrawableAccount {
    private final String id;
    private double balance;

    SavingsAccount(String id, double initialBalance) {
        this.id = id;
        this.balance = initialBalance;
    }

    public String accountId() { return id; }
    public double balance() { return balance; }

    public void deposit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Deposit must be > 0");
        balance += amount;
    }

    public void withdraw(double amount) {
        if (amount <= 0 || amount > balance) throw new IllegalArgumentException("Insufficient funds");
        balance -= amount;
    }
}

class CurrentAccount implements WithdrawableAccount {
    private final String id;
    private double balance;
    private final double overdraftLimit;

    CurrentAccount(String id, double initialBalance, double overdraftLimit) {
        this.id = id;
        this.balance = initialBalance;
        this.overdraftLimit = overdraftLimit;
    }

    public String accountId() { return id; }
    public double balance() { return balance; }

    public void deposit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Deposit must be > 0");
        balance += amount;
    }

    // Q2: Weakened precondition (allows overdraft up to limit) -> valid under LSP!
    public void withdraw(double amount) {
        if (amount <= 0 || amount > balance + overdraftLimit)
            throw new IllegalArgumentException("Exceeds overdraft limit");
        balance -= amount;
    }
}

class FixedDepositAccount implements BankAccount {
    private final String id;
    private double balance;
    private final int lockMonths;

    FixedDepositAccount(String id, double initialBalance, int lockMonths) {
        this.id = id;
        this.balance = initialBalance;
        this.lockMonths = lockMonths;
    }

    public String accountId() { return id; }
    public double balance() { return balance; }
    public void deposit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Deposit must be > 0");
        balance += amount;
    }

    double withdrawOnMaturity(int elapsedMonths) {
        if (elapsedMonths < lockMonths) throw new IllegalStateException("FD still locked");
        double payout = balance;
        balance = 0;
        return payout;
    }
}

public class CaseStudy2_OnlineBanking {

    // Q5: Caller expects ANY WithdrawableAccount to work without instanceof checks
    static void testWithdrawableSubstitutability(WithdrawableAccount acc) {
        double before = acc.balance();
        acc.withdraw(100.0);
        if (Math.abs((before - 100.0) - acc.balance()) > 0.001) {
            throw new AssertionError("LSP postcondition failed for " + acc.accountId());
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Co2 Case Study 2: Online Banking (Liskov Substitution Principle) ===");

        // Q3: Demonstrate how BrokenFixedDeposit breaks a caller
        LegacyBankAccount fdBroken = new BrokenFixedDeposit(1000);
        try {
            fdBroken.withdraw(100);
        } catch (UnsupportedOperationException ex) {
            System.out.println("Q3 LSP Violation caught on legacy hierarchy: " + ex.getMessage());
        }

        // Q4 & Q5: Test redesigned substitutable accounts
        List<WithdrawableAccount> withdrawables = List.of(
                new SavingsAccount("SAV-1", 1000.0),
                new CurrentAccount("CUR-1", 50.0, 500.0) // Overdraft weakens precondition safely
        );
        for (WithdrawableAccount acc : withdrawables) {
            testWithdrawableSubstitutability(acc);
            System.out.println("[PASS] Substitutability verified for " + acc.accountId() + " -> balance: " + acc.balance());
        }

        // FixedDepositAccount is safely a BankAccount (cannot accidentally be passed to withdraw-fee job)
        FixedDepositAccount fd = new FixedDepositAccount("FD-1", 5000.0, 12);
        fd.deposit(500.0);
        System.out.println("FD maturity payout (month 12): " + fd.withdrawOnMaturity(12));
    }
}
