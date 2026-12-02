import java.util.*;

/*
 * Case Study 2: E-Commerce Platform
 * Concepts: SRP & OCP, LSP & ISP, Composition vs Inheritance (3 + 4 vs 3 x 4),
 * Factory Method, Abstract Factory, Builder, Prototype, Object Pool, and Singleton costs.
 */

// Q2: ISP (separate interfaces so COD isn't forced to implement refund)
interface PaymentMethod {
    String pay(double amount);
}

interface Refundable {
    void refund(double amount);
}

class CardPayment implements PaymentMethod, Refundable {
    public String pay(double amount) { return "Paid $" + amount + " by Card"; }
    public void refund(double amount) { System.out.println("Refunded $" + amount + " to Card"); }
}

class UpiPayment implements PaymentMethod, Refundable {
    public String pay(double amount) { return "Paid $" + amount + " by UPI"; }
    public void refund(double amount) { System.out.println("Refunded $" + amount + " to UPI"); }
}

class CashOnDelivery implements PaymentMethod {
    public String pay(double amount) { return "Collect $" + amount + " on delivery"; }
}

// Q2: LSP-safe DiscountPolicy (never returns negative total)
interface DiscountPolicy {
    double applyDiscount(double total);
}

class TenPercentDiscount implements DiscountPolicy {
    public double applyDiscount(double total) { return total * 0.90; }
}

class NoDiscount implements DiscountPolicy {
    public double applyDiscount(double total) { return total; }
}

// Q3: Delivery axis (Composition: 3 payments + 4 deliveries = 7 classes instead of 3x4 = 12)
interface DeliveryService {
    String deliveryType();
    double fee();
}

class StandardDelivery implements DeliveryService {
    public String deliveryType() { return "Standard"; }
    public double fee() { return 5.0; }
}

class ExpressDelivery implements DeliveryService {
    public String deliveryType() { return "Express"; }
    public double fee() { return 15.0; }
}

// Q4: Factory Method for Product Creation
interface Product {
    String name();
    double price();
}

class SimpleProduct implements Product {
    private final String name;
    private final double price;
    SimpleProduct(String name, double price) { this.name = name; this.price = price; }
    public String name() { return name; }
    public double price() { return price; }
}

abstract class ProductFactory {
    abstract Product createProduct(String name, double price);
}

class ElectronicsFactory extends ProductFactory {
    Product createProduct(String name, double price) { return new SimpleProduct("[Electronics] " + name, price); }
}

// Q4: Abstract Factory for Regional Tax + Invoice Family
interface StoreRegionFactory {
    double computeTax(double amount);
    String formatInvoice(String orderId, double finalAmount);
}

class IndiaStoreFactory implements StoreRegionFactory {
    public double computeTax(double amount) { return amount * 0.18; }
    public String formatInvoice(String id, double total) { return "GST Invoice #" + id + " Total=" + total; }
}

class UsStoreFactory implements StoreRegionFactory {
    public double computeTax(double amount) { return amount * 0.08; }
    public String formatInvoice(String id, double total) { return "US Receipt #" + id + " Total=" + total; }
}

// Q4: Builder for Order
class Order {
    private final String orderId;
    private final List<Product> items;
    private final PaymentMethod payment;
    private final DeliveryService delivery;
    private final DiscountPolicy discount;

    private Order(Builder b) {
        this.orderId = b.orderId;
        this.items = b.items;
        this.payment = b.payment;
        this.delivery = b.delivery;
        this.discount = b.discount;
    }

    void processOrder(StoreRegionFactory region) {
        double subtotal = 0;
        for (Product p : items) subtotal += p.price();
        double afterDiscount = discount.applyDiscount(subtotal);
        double tax = region.computeTax(afterDiscount);
        double finalTotal = afterDiscount + tax + delivery.fee();

        System.out.println(region.formatInvoice(orderId, finalTotal));
        System.out.println("  " + payment.pay(finalTotal) + " | Delivery: " + delivery.deliveryType());
    }

    static class Builder {
        private final String orderId;
        private final List<Product> items = new ArrayList<>();
        private PaymentMethod payment;
        private DeliveryService delivery;
        private DiscountPolicy discount = new NoDiscount();

        Builder(String orderId) { this.orderId = orderId; }
        Builder addItem(Product p) { items.add(p); return this; }
        Builder payment(PaymentMethod p) { this.payment = p; return this; }
        Builder delivery(DeliveryService d) { this.delivery = d; return this; }
        Builder discount(DiscountPolicy d) { this.discount = d; return this; }
        Order build() { return new Order(this); }
    }
}

// Q5: Prototype example
class CartTemplate implements Cloneable {
    String coupon;
    CartTemplate(String coupon) { this.coupon = coupon; }
    public CartTemplate clone() { return new CartTemplate(this.coupon); }
}

public class CaseStudy2_EcommercePlatform {
    public static void main(String[] args) {
        System.out.println("=== Case Study 2: E-Commerce Platform ===");
        System.out.println("Q3 Composition: 3 payments + 4 deliveries = 7 classes (Inheritance = 12)");

        ProductFactory factory = new ElectronicsFactory();
        Product phone = factory.createProduct("Smartphone", 500.0);

        Order order = new Order.Builder("ORD-101")
                .addItem(phone)
                .discount(new TenPercentDiscount())
                .payment(new CardPayment())
                .delivery(new ExpressDelivery())
                .build();

        order.processOrder(new UsStoreFactory());

        CartTemplate template = new CartTemplate("STUDENT10");
        CartTemplate copy = template.clone();
        System.out.println("Q5 Prototype cloned coupon: " + copy.coupon);
    }
}
