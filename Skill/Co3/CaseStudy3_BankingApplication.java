import java.util.*;

/*
 * Case Study 3: Banking Application
 * Concepts: Adapter, Decorator + Proxy, Composite + Flyweight + Bridge,
 * 5-Flag State Explosion (2^5 = 32), and Behavioural Patterns.
 */

// Q1: Adapter Pattern (protects domain vocabulary from external gateway SDKs)
interface PaymentGateway {
    String sendMoney(String account, double amount);
}

class StripeLegacySdk {
    String chargeCardCents(String acc, long cents) {
        return "STRIPE-" + acc + "-" + cents;
    }
}

class RazorpaySdk {
    String makeTransfer(double amt, String target) {
        return "RAZORPAY-" + target + "-" + amt;
    }
}

class StripeAdapter implements PaymentGateway {
    private final StripeLegacySdk sdk = new StripeLegacySdk();
    public String sendMoney(String account, double amount) {
        return sdk.chargeCardCents(account, Math.round(amount * 100));
    }
}

class RazorpayAdapter implements PaymentGateway {
    private final RazorpaySdk sdk = new RazorpaySdk();
    public String sendMoney(String account, double amount) {
        return sdk.makeTransfer(amount, account);
    }
}

// Q2: Proxy + Decorator Stack
interface TransactionProcessor {
    String process(String account, double amount);
}

class CoreTransactionProcessor implements TransactionProcessor {
    private final PaymentGateway gateway;
    CoreTransactionProcessor(PaymentGateway gateway) { this.gateway = gateway; }
    public String process(String account, double amount) { return gateway.sendMoney(account, amount); }
}

class AuthProxy implements TransactionProcessor {
    private final TransactionProcessor target;
    private final Set<String> allowedAccounts;

    AuthProxy(TransactionProcessor target, Set<String> allowedAccounts) {
        this.target = target;
        this.allowedAccounts = allowedAccounts;
    }

    public String process(String account, double amount) {
        if (!allowedAccounts.contains(account)) throw new SecurityException("Blocked account: " + account);
        return target.process(account, amount);
    }
}

class LoggingDecorator implements TransactionProcessor {
    private final TransactionProcessor next;
    LoggingDecorator(TransactionProcessor next) { this.next = next; }
    public String process(String account, double amount) {
        System.out.println("[LOG] Starting transfer for " + account);
        String res = next.process(account, amount);
        System.out.println("[LOG] Completed: " + res);
        return res;
    }
}

class RetryDecorator implements TransactionProcessor {
    private final TransactionProcessor next;
    RetryDecorator(TransactionProcessor next) { this.next = next; }
    public String process(String account, double amount) {
        for (int i = 1; i <= 2; i++) {
            try { return next.process(account, amount); }
            catch (RuntimeException e) { if (i == 2) throw e; }
        }
        return "";
    }
}

// Q3: Composite + Flyweight + Bridge
class CurrencyFlyweight {
    static final Map<String, CurrencyFlyweight> CACHE = Map.of(
            "USD", new CurrencyFlyweight("USD", "$"),
            "INR", new CurrencyFlyweight("INR", "Rs.")
    );
    final String code, symbol;
    private CurrencyFlyweight(String code, String symbol) { this.code = code; this.symbol = symbol; }
}

interface InterestPolicy {
    double interest(double balance);
}

interface AccountNode {
    double totalBalance();
}

class BankAccount implements AccountNode {
    private final double balance;
    private final CurrencyFlyweight currency; // Flyweight
    private final InterestPolicy interestPolicy; // Bridge

    BankAccount(double balance, String currencyCode, InterestPolicy interestPolicy) {
        this.balance = balance;
        this.currency = CurrencyFlyweight.CACHE.get(currencyCode);
        this.interestPolicy = interestPolicy;
    }

    public double totalBalance() { return balance; }
    double yearlyInterest() { return interestPolicy.interest(balance); }
    String symbol() { return currency.symbol; }
}

class AccountGroup implements AccountNode {
    private final List<AccountNode> children = new ArrayList<>();
    void add(AccountNode node) { children.add(node); }
    public double totalBalance() {
        double sum = 0;
        for (AccountNode n : children) sum += n.totalBalance();
        return sum;
    }
}

// Q4: Transaction Lifecycle State Machine (replaces 5 boolean flags: 2^5 = 32 combinations)
enum TxState { INITIATED, VALIDATED, AUTHORIZED, SETTLED, FAILED }

// Q5: Observer for notifications & Chain of Responsibility for validation
interface TxObserver {
    void update(String event);
}

abstract class Validator {
    Validator next;
    Validator link(Validator next) { this.next = next; return next; }
    boolean check(double amount) {
        if (!test(amount)) return false;
        return next == null || next.check(amount);
    }
    abstract boolean test(double amount);
}

public class CaseStudy3_BankingApplication {
    public static void main(String[] args) {
        System.out.println("=== Case Study 3: Banking Application ===");

        // Q1 & Q2: Adapter + Proxy + Decorators
        TransactionProcessor pipeline = new AuthProxy(
                new LoggingDecorator(
                        new RetryDecorator(
                                new CoreTransactionProcessor(new StripeAdapter()))),
                Set.of("ACC-101")
        );
        pipeline.process("ACC-101", 250.0);

        // Q3: Composite + Flyweight + Bridge
        BankAccount savings = new BankAccount(10000, "USD", bal -> bal * 0.04);
        BankAccount checking = new BankAccount(3000, "USD", bal -> bal * 0.01);
        AccountGroup portfolio = new AccountGroup();
        portfolio.add(savings);
        portfolio.add(checking);
        System.out.println("Q3 Portfolio Balance: " + savings.symbol() + portfolio.totalBalance()
                + " | Savings Interest: " + savings.yearlyInterest());

        // Q4: 5 boolean flags = 2^5 = 32 states; explicit enum enforces valid lifecycle
        TxState state = TxState.INITIATED;
        state = TxState.VALIDATED;
        state = TxState.AUTHORIZED;
        state = TxState.SETTLED;
        System.out.println("Q4 5-flag total states=32 -> Explicit state machine final state: " + state);

        // Q5: Validation Chain + Observer
        Validator chain = new Validator() { boolean test(double amt) { return amt > 0; } };
        chain.link(new Validator() { boolean test(double amt) { return amt <= 50000; } });
        System.out.println("Q5 Validation chain passed (250.0): " + chain.check(250.0));

        List<TxObserver> observers = List.of(
                e -> System.out.println("[SMS] " + e),
                e -> System.out.println("[Email] " + e)
        );
        observers.forEach(o -> o.update("Transaction Settled"));
    }
}
