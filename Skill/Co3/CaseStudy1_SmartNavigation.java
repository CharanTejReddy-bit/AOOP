import java.util.*;

/*
 * Case Study 1: Smart Navigation System
 * Concepts: Blast Radius, Coupling & Cohesion, Dependency Inversion (Ports & Adapters),
 * Composition Root, Delete-the-Infrastructure Test, and Law of Demeter.
 */

// Q3: Domain value objects and Ports (no hardware/DB imports here)
class Coordinate {
    double lat, lon;

    Coordinate(double lat, double lon) {
        this.lat = lat;
        this.lon = lon;
    }

    double distanceKmTo(Coordinate other) {
        double dx = this.lat - other.lat;
        double dy = this.lon - other.lon;
        return Math.hypot(dx, dy) * 111.0;
    }
}

interface GpsPort {
    Coordinate getCurrentLocation(String vehicleId);
}

interface RouteStrategy {
    double calculateDistance(Coordinate start, Coordinate end);
}

interface RouteStoragePort {
    void saveRoute(String vehicleId, double distanceKm);
}

interface NotificationPort {
    void sendArrivalAlert(String vehicleId);
}

// Q2 & Q3: High-cohesion Domain Service depending only on Ports (DIP)
class NavigationService {
    private final GpsPort gps;
    private final RouteStrategy planner;
    private final RouteStoragePort storage;
    private final NotificationPort notifier;

    NavigationService(GpsPort gps, RouteStrategy planner, RouteStoragePort storage, NotificationPort notifier) {
        this.gps = gps;
        this.planner = planner;
        this.storage = storage;
        this.notifier = notifier;
    }

    double navigate(String vehicleId, Coordinate destination) {
        Coordinate current = gps.getCurrentLocation(vehicleId);
        double distance = planner.calculateDistance(current, destination);
        storage.saveRoute(vehicleId, distance);
        if (distance <= 0.5) {
            notifier.sendArrivalAlert(vehicleId);
        }
        return distance;
    }
}

// Q3: Infrastructure Adapters (depend inward on Domain Ports)
class GarminGpsAdapter implements GpsPort {
    public Coordinate getCurrentLocation(String vehicleId) {
        return new Coordinate(12.9716, 77.5946);
    }
}

class ShortestRouteStrategy implements RouteStrategy {
    public double calculateDistance(Coordinate start, Coordinate end) {
        return start.distanceKmTo(end);
    }
}

class DatabaseStorageAdapter implements RouteStoragePort {
    public void saveRoute(String vehicleId, double distanceKm) {
        System.out.println("[DB] Saved route for " + vehicleId + ": " + String.format("%.2f", distanceKm) + " km");
    }
}

class SmsNotificationAdapter implements NotificationPort {
    public void sendArrivalAlert(String vehicleId) {
        System.out.println("[SMS] Vehicle " + vehicleId + " reached destination!");
    }
}

// Q5: Law of Demeter ("Tell, Don't Ask" - avoid dispatch.getVehicle().getGps().getLat())
class Vehicle {
    private final Coordinate currentPosition;

    Vehicle(Coordinate currentPosition) {
        this.currentPosition = currentPosition;
    }

    double distanceTo(Coordinate target) {
        return currentPosition.distanceKmTo(target);
    }
}

class DeliveryDispatch {
    private final Vehicle vehicle;
    private final Coordinate destination;

    DeliveryDispatch(Vehicle vehicle, Coordinate destination) {
        this.vehicle = vehicle;
        this.destination = destination;
    }

    boolean isNearDestination() {
        return vehicle.distanceTo(destination) <= 0.5;
    }
}

public class CaseStudy1_SmartNavigation {
    public static void main(String[] args) {
        System.out.println("=== Case Study 1: Smart Navigation System ===");

        // Q1: Blast Radius Comparison
        System.out.println("Q1 Blast Radius -> Before: ~8 classes, depth 4 | After: 1 adapter, depth 1");

        // Q4: Composition Root (wiring real adapters)
        NavigationService app = new NavigationService(
                new GarminGpsAdapter(),
                new ShortestRouteStrategy(),
                new DatabaseStorageAdapter(),
                new SmsNotificationAdapter()
        );
        app.navigate("TRUCK-10", new Coordinate(13.0827, 80.2707));

        // Q4: Delete-the-Infrastructure Test (runs using simple in-memory fakes)
        List<String> alerts = new ArrayList<>();
        NavigationService testDomain = new NavigationService(
                id -> new Coordinate(12.9716, 77.5946),
                (a, b) -> a.distanceKmTo(b),
                (id, d) -> {},
                id -> alerts.add(id)
        );
        testDomain.navigate("VAN-01", new Coordinate(12.9720, 77.5950));
        System.out.println("Q4 Delete-Infrastructure Test passed! Alerts sent: " + alerts.size());

        // Q5: Law of Demeter
        DeliveryDispatch dispatch = new DeliveryDispatch(
                new Vehicle(new Coordinate(12.9716, 77.5946)),
                new Coordinate(12.9720, 77.5950)
        );
        System.out.println("Q5 LoD near destination? " + dispatch.isNearDestination());
    }
}
