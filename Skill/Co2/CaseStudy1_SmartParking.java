import java.util.*;

/*
 * Case Study 1 (Co2 / M3): Smart Parking Management System - Design by Contract
 * Covers:
 * Q1: Preconditions, Postconditions, Class Invariants + 6 non-signature contract clauses
 * Q2: SpotAllocator interface with Javadoc contract BEFORE implementation
 * Q3: Three compliant implementations
 * Q4: Common contract-testing suite + Saboteur detection
 * Q5: Caller vs Implementer responsibility analysis
 */

enum VehicleType { BIKE, CAR, EV }

/**
 * Q2: SpotAllocator Contract (designed before implementations).
 *
 * Class Invariants:
 * 1. 0 <= availableSpots() <= totalCapacity()
 * 2. No parking spot can be assigned to two vehicles at the same time.
 *
 * 6 Additional Contract Clauses (not visible in method signatures):
 * 1. Null-rejection: vehicleId and type must never be null (throws IllegalArgumentException).
 * 2. Atomicity on failure: if allocation returns Optional.empty(), free spot count must NOT change.
 * 3. No double-allocation: same vehicleId cannot hold two active spots simultaneously.
 * 4. Spot ID validity: returned spotId must be non-blank and belong to this allocator.
 * 5. Idempotent/safe release check: releasing an unknown spot must throw IllegalArgumentException (no silent corruption).
 * 6. Conservation of capacity: allocate (+1 occupied) then release (-1 occupied) restores exact availableSpots().
 */
interface SpotAllocator {

    /**
     * Allocates a parking spot for the given vehicle.
     *
     * @pre vehicleId != null && !vehicleId.isBlank() && type != null
     * @pre !hasActiveSpot(vehicleId)
     * @post if present: availableSpots() == old(availableSpots()) - 1
     * @post if empty: availableSpots() == old(availableSpots())
     *
     * @param vehicleId unique non-blank vehicle registration ID
     * @param type vehicle category
     * @return Optional containing allocated spot ID, or empty if lot/type is full
     * @throws IllegalArgumentException if vehicleId is null/blank, type is null, or vehicle already parked
     */
    Optional<String> allocateSpot(String vehicleId, VehicleType type);

    /**
     * Releases an occupied parking spot.
     *
     * @pre spotId != null && !spotId.isBlank()
     * @post availableSpots() == old(availableSpots()) + 1
     *
     * @param spotId active spot identifier
     * @throws IllegalArgumentException if spotId is unknown or not currently occupied
     */
    void releaseSpot(String spotId);

    int availableSpots();
    int totalCapacity();
    boolean hasActiveSpot(String vehicleId);
}

// Q3 Implementation 1: Simple First-Available Allocator
class FirstAvailableAllocator implements SpotAllocator {
    private final int capacity;
    private final Queue<String> freeSpots = new ArrayDeque<>();
    private final Map<String, String> spotToVehicle = new HashMap<>();

    FirstAvailableAllocator(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be > 0");
        this.capacity = capacity;
        for (int i = 1; i <= capacity; i++) freeSpots.add("SPOT-" + i);
    }

    public Optional<String> allocateSpot(String vehicleId, VehicleType type) {
        if (vehicleId == null || vehicleId.isBlank() || type == null)
            throw new IllegalArgumentException("Invalid vehicle details");
        if (hasActiveSpot(vehicleId))
            throw new IllegalArgumentException("Vehicle already parked: " + vehicleId);
        if (freeSpots.isEmpty()) return Optional.empty();

        String spot = freeSpots.poll();
        spotToVehicle.put(spot, vehicleId);
        return Optional.of(spot);
    }

    public void releaseSpot(String spotId) {
        if (spotId == null || !spotToVehicle.containsKey(spotId))
            throw new IllegalArgumentException("Unknown or free spot: " + spotId);
        spotToVehicle.remove(spotId);
        freeSpots.offer(spotId);
    }

    public int availableSpots() { return freeSpots.size(); }
    public int totalCapacity() { return capacity; }
    public boolean hasActiveSpot(String vehicleId) { return spotToVehicle.containsValue(vehicleId); }
}

// Q3 Implementation 2: Vehicle-Type Aware Allocator (reserves EV/Bike/Car spots, falls back safely)
class VehicleTypeAllocator implements SpotAllocator {
    private final int capacity;
    private final List<String> allSpots = new ArrayList<>();
    private final Map<String, String> occupied = new HashMap<>();

    VehicleTypeAllocator(int capacity) {
        this.capacity = capacity;
        for (int i = 1; i <= capacity; i++) allSpots.add("ZONE-" + i);
    }

    public Optional<String> allocateSpot(String vehicleId, VehicleType type) {
        if (vehicleId == null || vehicleId.isBlank() || type == null)
            throw new IllegalArgumentException("Invalid input");
        if (hasActiveSpot(vehicleId))
            throw new IllegalArgumentException("Duplicate vehicle: " + vehicleId);

        // Prefer end spots for EVs, front spots for others
        List<String> order = (type == VehicleType.EV) ? reversed(allSpots) : allSpots;
        for (String spot : order) {
            if (!occupied.containsKey(spot)) {
                occupied.put(spot, vehicleId);
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }

    private List<String> reversed(List<String> list) {
        List<String> copy = new ArrayList<>(list);
        Collections.reverse(copy);
        return copy;
    }

    public void releaseSpot(String spotId) {
        if (spotId == null || occupied.remove(spotId) == null)
            throw new IllegalArgumentException("Spot not occupied: " + spotId);
    }

    public int availableSpots() { return capacity - occupied.size(); }
    public int totalCapacity() { return capacity; }
    public boolean hasActiveSpot(String vehicleId) { return occupied.containsValue(vehicleId); }
}

// Q3 Implementation 3: Priority-Order Allocator (uses TreeSet for deterministic lowest spot number)
class PriorityZoneAllocator implements SpotAllocator {
    private final int capacity;
    private final TreeSet<String> available = new TreeSet<>();
    private final Map<String, String> assigned = new HashMap<>();

    PriorityZoneAllocator(int capacity) {
        this.capacity = capacity;
        for (int i = 1; i <= capacity; i++) available.add("P-" + i);
    }

    public Optional<String> allocateSpot(String vehicleId, VehicleType type) {
        if (vehicleId == null || vehicleId.isBlank() || type == null)
            throw new IllegalArgumentException("Invalid arguments");
        if (hasActiveSpot(vehicleId))
            throw new IllegalArgumentException("Already allocated: " + vehicleId);
        if (available.isEmpty()) return Optional.empty();

        String spot = available.pollFirst();
        assigned.put(spot, vehicleId);
        return Optional.of(spot);
    }

    public void releaseSpot(String spotId) {
        if (spotId == null || assigned.remove(spotId) == null)
            throw new IllegalArgumentException("Invalid spotId: " + spotId);
        available.add(spotId);
    }

    public int availableSpots() { return available.size(); }
    public int totalCapacity() { return capacity; }
    public boolean hasActiveSpot(String vehicleId) { return assigned.containsValue(vehicleId); }
}

// Q4 Saboteur: Intentionally breaks contract (allows null & forgets to decrement availableSpots)
class SaboteurAllocator implements SpotAllocator {
    private final int capacity;
    SaboteurAllocator(int capacity) { this.capacity = capacity; }

    public Optional<String> allocateSpot(String vehicleId, VehicleType type) {
        // Violation 1: Accepts null without throwing IllegalArgumentException
        // Violation 2: Returns spot without reducing availableSpots()
        return Optional.of("FAKE-1");
    }
    public void releaseSpot(String spotId) { /* Violation 3: Silent no-op on unknown spot */ }
    public int availableSpots() { return capacity; }
    public int totalCapacity() { return capacity; }
    public boolean hasActiveSpot(String vehicleId) { return false; }
}

public class CaseStudy1_SmartParking {

    // Q4: Common Contract-Testing Suite executed identically on all implementations
    static void runContractSuite(SpotAllocator allocator, String name) {
        int startFree = allocator.availableSpots();
        assertRule(startFree == allocator.totalCapacity(), name + ": Initial available != capacity");

        // 1. Precondition check: null vehicleId must fail
        boolean rejectedNull = false;
        try { allocator.allocateSpot(null, VehicleType.CAR); }
        catch (IllegalArgumentException e) { rejectedNull = true; }
        assertRule(rejectedNull, name + ": Failed precondition - accepted null vehicleId");

        // 2. Postcondition check: allocation decreases availableSpots by 1
        Optional<String> spot = allocator.allocateSpot("KA-01-1234", VehicleType.CAR);
        assertRule(spot.isPresent() && !spot.get().isBlank(), name + ": Expected valid spot");
        assertRule(allocator.availableSpots() == startFree - 1, name + ": Postcondition failed - count did not drop");

        // 3. No double booking check
        boolean rejectedDup = false;
        try { allocator.allocateSpot("KA-01-1234", VehicleType.CAR); }
        catch (IllegalArgumentException e) { rejectedDup = true; }
        assertRule(rejectedDup, name + ": Allowed duplicate active vehicle");

        // 4. Conservation check: release restores capacity
        allocator.releaseSpot(spot.get());
        assertRule(allocator.availableSpots() == startFree, name + ": Capacity not restored after release");

        System.out.println("[PASS] Contract suite passed for: " + name);
    }

    static void assertRule(boolean ok, String msg) {
        if (!ok) throw new AssertionError("CONTRACT VIOLATION -> " + msg);
    }

    public static void main(String[] args) {
        System.out.println("=== Co2 Case Study 1: Smart Parking (Design by Contract) ===");

        runContractSuite(new FirstAvailableAllocator(3), "FirstAvailableAllocator");
        runContractSuite(new VehicleTypeAllocator(3), "VehicleTypeAllocator");
        runContractSuite(new PriorityZoneAllocator(3), "PriorityZoneAllocator");

        // Run against Saboteur to show contract suite catches implementer violations
        try {
            runContractSuite(new SaboteurAllocator(3), "SaboteurAllocator");
        } catch (AssertionError caught) {
            System.out.println("[DETECTED] Saboteur caught -> " + caught.getMessage());
        }

        // Q5 Summary:
        // Caller Violation: passing null/blank vehicleId, parking duplicate car, releasing unknown spot.
        // Implementer Violation: returning occupied spot, not updating availableSpots(), violating invariants.
        System.out.println("Q5 Faults: Invalid inputs = Caller fault | Broken state/postconditions = Implementer fault");
    }
}
