import java.util.*;

/*
 * Case Study 5 (Co2 / M3): Hospital Management System - Cost of Change & SOLID Principles
 * Covers:
 * Q1: Identifying coupling sources
 * Q2: SRP & OCP in Patient Registration and Billing
 * Q3: LSP & ISP in Diagnostic & Medical Services
 * Q4: DIP + Strategy, Factory, and Observer patterns
 * Q5: Architecture comparison (Maintainability, Testability, Extensibility, Cost of Change)
 */

// Q2: SRP - Patient Registration has only one job (managing patient records)
record Patient(String id, String name, String category) {}

class PatientRegistry {
    private final Map<String, Patient> store = new HashMap<>();

    void register(Patient patient) {
        store.put(patient.id(), patient);
        System.out.println("[Registry] Registered patient: " + patient.name());
    }

    Optional<Patient> find(String id) { return Optional.ofNullable(store.get(id)); }
}

// Q2 & Q4: OCP + Strategy + DIP for Billing (add new discount/insurance rules without editing BillingService)
interface BillingStrategy {
    double calculateFinalBill(double baseAmount);
}

class StandardBilling implements BillingStrategy {
    public double calculateFinalBill(double baseAmount) { return baseAmount; }
}

class InsuranceBilling implements BillingStrategy {
    public double calculateFinalBill(double baseAmount) { return baseAmount * 0.20; } // 80% covered
}

class BillingService {
    double generateBill(String patientName, double baseAmount, BillingStrategy strategy) {
        double finalFee = strategy.calculateFinalBill(baseAmount);
        System.out.println("[Billing] " + patientName + " final bill: $" + finalFee);
        return finalFee;
    }
}

// Q3: ISP & LSP for Diagnostic / Medical Services
interface DiagnosticService {
    String runTest(String patientId);
}

interface ReportGeneratable {
    String generateReport(String patientId);
}

class BloodLabService implements DiagnosticService, ReportGeneratable {
    public String runTest(String patientId) { return "Blood panel completed for " + patientId; }
    public String generateReport(String patientId) { return "PDF Report: Normal CBC for " + patientId; }
}

class XRayService implements DiagnosticService {
    public String runTest(String patientId) { return "X-Ray scan captured for " + patientId; }
}

// Q4: Factory for Hospital Departments (easy to add new departments)
class DepartmentFactory {
    static DiagnosticService createService(String department) {
        return switch (department.toUpperCase()) {
            case "LAB" -> new BloodLabService();
            case "RADIOLOGY" -> new XRayService();
            default -> throw new IllegalArgumentException("Unknown department: " + department);
        };
    }
}

// Q4: Observer for Appointment Scheduling Notifications
interface AppointmentObserver {
    void onBooked(String patientName, String slot);
}

class AppointmentScheduler {
    private final List<AppointmentObserver> observers = new ArrayList<>();
    void addObserver(AppointmentObserver obs) { observers.add(obs); }

    void bookAppointment(String patientName, String slot) {
        System.out.println("[Scheduler] Booked " + patientName + " at " + slot);
        for (AppointmentObserver o : observers) o.onBooked(patientName, slot);
    }
}

public class CaseStudy5_HospitalManagement {
    public static void main(String[] args) {
        System.out.println("=== Co2 Case Study 5: Hospital Management (SOLID & Cost of Change) ===");

        // 1. SRP: Registration
        PatientRegistry registry = new PatientRegistry();
        Patient p = new Patient("PAT-1", "Aarav", "INSURED");
        registry.register(p);

        // 2. Observer: Appointment notifications
        AppointmentScheduler scheduler = new AppointmentScheduler();
        scheduler.addObserver((name, slot) -> System.out.println("  [SMS] Reminder sent to " + name + " for " + slot));
        scheduler.addObserver((name, slot) -> System.out.println("  [DoctorPortal] Added " + name + " at " + slot));
        scheduler.bookAppointment(p.name(), "10:30 AM");

        // 3. Factory + ISP/LSP: Diagnostics
        DiagnosticService lab = DepartmentFactory.createService("LAB");
        System.out.println("[Diagnostics] " + lab.runTest(p.id()));

        // 4. Strategy + OCP: Billing
        BillingService billing = new BillingService();
        billing.generateBill(p.name(), 1000.0, new InsuranceBilling());

        // Q5 Summary
        System.out.println("Q5 Result: New departments/billing rules need only 1 new class instead of editing core modules.");
    }
}
