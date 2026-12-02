import java.util.*;

/*
 * Case Study 4 (Co2 / M3): E-Commerce Order Processing - Contract Testing & Debugging
 * Covers:
 * Q1: Preconditions, Postconditions, and Invariants for PaymentProcessor
 * Q2: CreditCard, UPI, and NetBanking implementations
 * Q3: Reusable contract-testing suite without modifying test cases
 * Q4: Debugging runtime exceptions (Caller vs Implementer fault)
 * Q5: Design autopsy & fix of an intentionally defective payment processor
 */

enum TxStatus { SUCCESS, FAILED }

record PaymentResult(TxStatus status, String transactionId, String message) {}

/**
 * Q1 PaymentProcessor Contract:
 * - Preconditions: orderId != null && !orderId.isBlank(); amount > 0
 * - Postconditions: returns non-null PaymentResult; if SUCCESS, transactionId is non-blank.
 * - Invariant: totalProcessed() >= 0 and increases ONLY when status == SUCCESS.
 */
interface PaymentProcessor {
    PaymentResult processPayment(String orderId, double amount);
    double totalProcessed();
}

// Q2: Three compliant implementations
class CreditCardPayment implements PaymentProcessor {
    private double total = 0;

    public PaymentResult processPayment(String orderId, double amount) {
        if (orderId == null || orderId.isBlank() || amount <= 0)
            throw new IllegalArgumentException("Invalid orderId or amount");
        total += amount;
        return new PaymentResult(TxStatus.SUCCESS, "CC-" + orderId, "Charged Credit Card");
    }

    public double totalProcessed() { return total; }
}

class UpiPayment implements PaymentProcessor {
    private double total = 0;

    public PaymentResult processPayment(String orderId, double amount) {
        if (orderId == null || orderId.isBlank() || amount <= 0)
            throw new IllegalArgumentException("Invalid orderId or amount");
        total += amount;
        return new PaymentResult(TxStatus.SUCCESS, "UPI-" + orderId, "Paid via UPI");
    }

    public double totalProcessed() { return total; }
}

class NetBankingPayment implements PaymentProcessor {
    private double total = 0;

    public PaymentResult processPayment(String orderId, double amount) {
        if (orderId == null || orderId.isBlank() || amount <= 0)
            throw new IllegalArgumentException("Invalid orderId or amount");
        total += amount;
        return new PaymentResult(TxStatus.SUCCESS, "NB-" + orderId, "Paid via NetBanking");
    }

    public double totalProcessed() { return total; }
}

// Q5: Intentionally Defective Implementation (Design Autopsy target)
class DefectivePaymentProcessor implements PaymentProcessor {
    private double total = 0;

    public PaymentResult processPayment(String orderId, double amount) {
        // Defect 1: Accepts negative/zero amounts without throwing IllegalArgumentException
        // Defect 2: Corrupts invariant (adds negative amount to total)
        total += amount;
        // Defect 3: Returns SUCCESS with null transactionId (violates postcondition)
        return new PaymentResult(TxStatus.SUCCESS, null, "Buggy OK");
    }

    public double totalProcessed() { return total; }
}

public class CaseStudy4_EcommerceOrders {

    // Q3: Reusable Contract-Testing Suite (works for ANY PaymentProcessor)
    static void runPaymentContractSuite(PaymentProcessor processor, String name) {
        // Test 1: Precondition - reject amount <= 0
        boolean rejectedZero = false;
        try { processor.processPayment("ORD-0", 0); }
        catch (IllegalArgumentException e) { rejectedZero = true; }
        if (!rejectedZero) throw new AssertionError(name + " violated precondition: accepted amount=0");

        // Test 2: Precondition - reject null orderId
        boolean rejectedNull = false;
        try { processor.processPayment(null, 50.0); }
        catch (IllegalArgumentException e) { rejectedNull = true; }
        if (!rejectedNull) throw new AssertionError(name + " violated precondition: accepted null orderId");

        // Test 3: Postcondition & Invariant on valid payment
        double before = processor.totalProcessed();
        PaymentResult res = processor.processPayment("ORD-100", 250.0);
        if (res == null) throw new AssertionError(name + " returned null result");
        if (res.status() == TxStatus.SUCCESS) {
            if (res.transactionId() == null || res.transactionId().isBlank())
                throw new AssertionError(name + " returned SUCCESS with blank transactionId");
            if (Math.abs((before + 250.0) - processor.totalProcessed()) > 0.001)
                throw new AssertionError(name + " violated totalProcessed invariant");
        }

        System.out.println("[PASS] Contract suite passed for: " + name);
    }

    public static void main(String[] args) {
        System.out.println("=== Co2 Case Study 4: E-Commerce Payment Contracts ===");

        List<PaymentProcessor> processors = List.of(
                new CreditCardPayment(),
                new UpiPayment(),
                new NetBankingPayment()
        );

        for (PaymentProcessor p : processors) {
            runPaymentContractSuite(p, p.getClass().getSimpleName());
        }

        // Q4 & Q5: Run contract suite on DefectivePaymentProcessor to demonstrate detection
        try {
            runPaymentContractSuite(new DefectivePaymentProcessor(), "DefectivePaymentProcessor");
        } catch (AssertionError failure) {
            System.out.println("[CAUGHT DEFECT] " + failure.getMessage());
        }

        // Q4 Fault Attribution:
        // IllegalArgumentException on amount=-10 -> Caller broke precondition.
        // NullPointerException on valid inputs or null txId -> Implementer broke contract.
        System.out.println("Q4 Attribution: Bad input = Caller fault | Null/corrupt result on valid input = Implementer fault");
    }
}
