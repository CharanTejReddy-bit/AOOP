import java.lang.annotation.*;
import java.lang.reflect.Field;
import java.util.*;

/*
 * Case Study 5: Hospital Infrastructure Management
 * Concepts: Fixing God Class & Anaemic Domain Model, Composite Facilities,
 * Adapter + Decorator + Proxy Gateway Stack, Custom @SingleResponsibility Annotation,
 * Reflection-based Build Check, Characterization Tests, and YAGNI.
 */

// Q4: Custom Annotation for design validation
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface SingleResponsibility {
    String actor();
    int maxDependencies() default 3;
}

// Q3: Composite Hospital Facility Hierarchy + Rich Domain Model (fixes Anaemic Model)
interface Facility {
    int totalBeds();
    int freeBeds();
}

class HospitalRoom implements Facility {
    private final String roomName;
    private final int beds;
    private int occupied = 0;

    HospitalRoom(String roomName, int beds) {
        this.roomName = roomName;
        this.beds = beds;
    }

    void admitPatient() {
        if (occupied >= beds) throw new IllegalStateException(roomName + " is full!");
        occupied++;
    }

    public int totalBeds() { return beds; }
    public int freeBeds() { return beds - occupied; }
}

class HospitalWard implements Facility {
    private final List<Facility> units = new ArrayList<>();
    void add(Facility f) { units.add(f); }
    public int totalBeds() { return units.stream().mapToInt(Facility::totalBeds).sum(); }
    public int freeBeds() { return units.stream().mapToInt(Facility::freeBeds).sum(); }
}

// Q3: Diagnostic Gateway Stack (Adapter + Decorator + Proxy)
interface DiagnosticGateway {
    String sendLabOrder(String patientId, String test, String role);
}

class FhirLabAdapter implements DiagnosticGateway {
    public String sendLabOrder(String patientId, String test, String role) {
        return "FHIR-ORDER[" + patientId + ":" + test + "]";
    }
}

class AuditLoggingDecorator implements DiagnosticGateway {
    private final DiagnosticGateway next;
    AuditLoggingDecorator(DiagnosticGateway next) { this.next = next; }
    public String sendLabOrder(String patientId, String test, String role) {
        System.out.println("[AUDIT] Lab test " + test + " ordered by " + role);
        return next.sendLabOrder(patientId, test, role);
    }
}

class DoctorOnlyProxy implements DiagnosticGateway {
    private final DiagnosticGateway target;
    DoctorOnlyProxy(DiagnosticGateway target) { this.target = target; }
    public String sendLabOrder(String patientId, String test, String role) {
        if (!"DOCTOR".equals(role)) throw new SecurityException("Access denied for role: " + role);
        return target.sendLabOrder(patientId, test, role);
    }
}

// Q1 & Q2: Cohesive Services split out from HospitalManagement God Class
@SingleResponsibility(actor = "FacilityOps", maxDependencies = 2)
class AdmissionService {
    private final List<String> alerts;
    AdmissionService(List<String> alerts) { this.alerts = alerts; }
    void admit(HospitalRoom room) {
        room.admitPatient();
        if (room.freeBeds() == 0) alerts.add("Room full alert!");
    }
}

@SingleResponsibility(actor = "ClinicalDiagnostics", maxDependencies = 2)
class DiagnosticService {
    private final DiagnosticGateway gateway;
    DiagnosticService(DiagnosticGateway gateway) { this.gateway = gateway; }
    String order(String patientId, String test, String role) {
        return gateway.sendLabOrder(patientId, test, role);
    }
}

public class CaseStudy5_HospitalManagement {

    // Q2: Characterization test locking existing behavior during refactoring
    static void runCharacterizationTests(AdmissionService admissions, DiagnosticService diagnostics) {
        HospitalRoom icu = new HospitalRoom("ICU-1", 1);
        admissions.admit(icu);
        if (icu.freeBeds() != 0) throw new AssertionError("Expected 0 free beds");

        String res = diagnostics.order("P-10", "CBC", "DOCTOR");
        if (!res.startsWith("FHIR-ORDER")) throw new AssertionError("Unexpected lab response");

        boolean blocked = false;
        try { diagnostics.order("P-10", "CBC", "GUEST"); }
        catch (SecurityException e) { blocked = true; }
        if (!blocked) throw new AssertionError("Proxy failed to block non-doctor");

        System.out.println("[PASS] Q2 Characterization tests passed.");
    }

    // Q4: Reflection check verifying @SingleResponsibility rules (fails build if violated)
    static void verifyDesignRulesWithReflection(Class<?>... services) {
        for (Class<?> cls : services) {
            SingleResponsibility rule = cls.getAnnotation(SingleResponsibility.class);
            if (rule == null) throw new AssertionError(cls.getSimpleName() + " missing @SingleResponsibility");

            Field[] fields = cls.getDeclaredFields();
            if (fields.length > rule.maxDependencies()) {
                throw new AssertionError(cls.getSimpleName() + " has too many dependencies: " + fields.length);
            }
        }
        System.out.println("[PASS] Q4 Reflection @SingleResponsibility validation passed.");
    }

    public static void main(String[] args) {
        System.out.println("=== Case Study 5: Hospital Infrastructure Management ===");

        HospitalRoom r1 = new HospitalRoom("Ward-A1", 2);
        HospitalRoom r2 = new HospitalRoom("Ward-A2", 2);
        HospitalWard ward = new HospitalWard();
        ward.add(r1);
        ward.add(r2);

        List<String> alerts = new ArrayList<>();
        AdmissionService admissions = new AdmissionService(alerts);
        admissions.admit(r1);
        System.out.println("Q3 Ward beds -> Total: " + ward.totalBeds() + ", Free: " + ward.freeBeds());

        DiagnosticGateway stack = new DoctorOnlyProxy(new AuditLoggingDecorator(new FhirLabAdapter()));
        DiagnosticService diagnostics = new DiagnosticService(stack);

        runCharacterizationTests(admissions, diagnostics);
        verifyDesignRulesWithReflection(AdmissionService.class, DiagnosticService.class);
    }
}
