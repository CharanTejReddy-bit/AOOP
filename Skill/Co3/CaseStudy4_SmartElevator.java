import java.util.*;
import java.util.function.*;

/*
 * Case Study 4: Smart Elevator Management System
 * Concepts: 4-Flag State Explosion (2^4 = 16), Sealed Classes, Strategy vs Template Method,
 * Observer Event Bus, Command + Chain of Responsibility + Functional Interfaces, and Streams.
 */

// Q2: Sealed State Hierarchy (prevents invalid combinations like Moving + DoorOpen)
sealed interface ElevatorState permits IdleClosed, IdleOpen, Moving, Emergency, Maintenance {}
record IdleClosed(int floor) implements ElevatorState {}
record IdleOpen(int floor) implements ElevatorState {}
record Moving(int fromFloor, int toFloor) implements ElevatorState {}
record Emergency(int floor) implements ElevatorState {}
record Maintenance(int floor) implements ElevatorState {}

// Q2: Template Method vs Strategy
interface DispatchStrategy {
    int pickElevator(int targetFloor, List<Integer> floors);
}

abstract class ElevatorControllerTemplate {
    final void serveRequest(int targetFloor) {
        if (targetFloor < 1 || targetFloor > 20) throw new IllegalArgumentException("Bad floor");
        moveCar(targetFloor);
        openDoors();
    }
    abstract void moveCar(int floor);
    void openDoors() { System.out.println("[Template] Doors opened."); }
}

// Q3: Observer Event Bus
interface ElevatorListener {
    void onEvent(String eventMessage);
}

class ElevatorEventBus {
    private final List<ElevatorListener> listeners = new ArrayList<>();
    void subscribe(ElevatorListener l) { listeners.add(l); }
    void unsubscribe(ElevatorListener l) { listeners.remove(l); }
    void publish(String msg) {
        for (ElevatorListener l : new ArrayList<>(listeners)) {
            try { l.onEvent(msg); }
            catch (Exception e) { System.out.println("Subscriber failed safely: " + e.getMessage()); }
        }
    }
}

// Q4: Command & Chain of Responsibility
interface ElevatorCommand {
    void execute();
}

abstract class RequestFilter {
    RequestFilter next;
    RequestFilter link(RequestFilter next) { this.next = next; return next; }
    boolean allow(int floor, boolean emergency) {
        if (!check(floor, emergency)) return false;
        return next == null || next.allow(floor, emergency);
    }
    abstract boolean check(int floor, boolean emergency);
}

public class CaseStudy4_SmartElevator {

    static ElevatorState handleFloorRequest(ElevatorState state, int targetFloor) {
        if (state instanceof IdleClosed ic) {
            return targetFloor == ic.floor() ? new IdleOpen(ic.floor()) : new Moving(ic.floor(), targetFloor);
        } else if (state instanceof Emergency || state instanceof Maintenance) {
            System.out.println("Request rejected in " + state.getClass().getSimpleName());
            return state;
        }
        return state;
    }

    public static void main(String[] args) {
        System.out.println("=== Case Study 4: Smart Elevator System ===");

        // Q1: 4 boolean flags = 2^4 = 16 combinations (7 valid, 9 invalid like Moving+DoorOpen)
        System.out.println("Q1 4-Flag combinations = 16 total (7 valid, 9 invalid)");
        ElevatorState state = new IdleClosed(1);
        state = handleFloorRequest(state, 5);
        System.out.println("Q2 State after request(5): " + state);

        // Q2: Strategy (runtime swappable) vs Template Method
        DispatchStrategy nearest = (target, list) -> list.stream()
                .min(Comparator.comparingInt(f -> Math.abs(f - target))).orElse(1);
        System.out.println("Q2 Nearest elevator at floor: " + nearest.pickElevator(6, List.of(2, 5, 10)));

        // Q3: Observer Event Bus
        ElevatorEventBus bus = new ElevatorEventBus();
        ElevatorListener panel = msg -> System.out.println("[Panel] " + msg);
        bus.subscribe(panel);
        bus.publish("Floor 5 requested");
        bus.unsubscribe(panel);

        // Q4: Chain of Responsibility + Command + Functional Interfaces
        RequestFilter chain = new RequestFilter() { boolean check(int f, boolean e) { return !e; } };
        chain.link(new RequestFilter() { boolean check(int f, boolean e) { return f >= 1 && f <= 20; } });

        Predicate<Integer> notRestrictedFloor = f -> f != 13;
        Function<Integer, Integer> etaSeconds = f -> f * 2;
        Consumer<String> log = System.out::println;
        Supplier<String> idleStatus = () -> "Elevator Ready";

        int reqFloor = 8;
        if (chain.allow(reqFloor, false) && notRestrictedFloor.test(reqFloor)) {
            ElevatorCommand cmd = () -> log.accept("Q4 Command moving to floor " + reqFloor
                    + " (ETA " + etaSeconds.apply(reqFloor) + "s)");
            cmd.execute();
        } else {
            log.accept(idleStatus.get());
        }

        // Q5: Streams laziness & parallelStream() ordering warning
        List<Integer> floors = List.of(3, 8, 12, 4);
        var stream = floors.stream().filter(f -> f > 5);
        System.out.println("Q5 First floor > 5 (lazy): " + stream.findFirst().orElse(-1));
        try {
            stream.count(); // Throws IllegalStateException because stream is single-use
        } catch (IllegalStateException ex) {
            System.out.println("Q5 Stream single-use error caught: " + ex.getMessage());
        }
        System.out.print("Q5 parallelStream() unordered output: ");
        floors.parallelStream().forEach(f -> System.out.print(f + " "));
        System.out.println();
    }
}
