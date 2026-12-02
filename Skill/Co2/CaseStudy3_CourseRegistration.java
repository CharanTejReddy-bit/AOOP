import java.util.*;

/*
 * Case Study 3 (Co2 / M3): University Course Registration System
 * Concepts: Interfaces vs Abstract Classes vs Sealed Classes,
 * Role-based Interfaces (Registerable, Assessable, PrerequisiteCheckable),
 * Interface Segregation Principle (ISP), and Sealed Course Hierarchy.
 */

// Q2 & Q3: Role-based small interfaces (ISP: courses implement only what they need)
interface Registerable {
    boolean registerStudent(String studentId);
}

interface Assessable {
    double calculateFinalGrade(double examScore, double internalScore);
}

interface PrerequisiteCheckable {
    boolean meetsPrerequisites(Set<String> completedCourses);
}

// Q4: Sealed Class Hierarchy establishes a closed contract for all official course types
sealed abstract class Course permits RegularCourse, LabCourse, ElectiveCourse, ResearchCourse {
    private final String code;
    private final String title;
    private final int maxSeats;
    protected final List<String> enrolled = new ArrayList<>();

    Course(String code, String title, int maxSeats) {
        this.code = code;
        this.title = title;
        this.maxSeats = maxSeats;
    }

    String code() { return code; }
    String title() { return title; }
    int seatsRemaining() { return maxSeats - enrolled.size(); }
}

final class RegularCourse extends Course implements Registerable, Assessable, PrerequisiteCheckable {
    private final String requiredCourse;

    RegularCourse(String code, String title, int maxSeats, String requiredCourse) {
        super(code, title, maxSeats);
        this.requiredCourse = requiredCourse;
    }

    public boolean registerStudent(String studentId) {
        if (seatsRemaining() <= 0) return false;
        enrolled.add(studentId);
        return true;
    }

    public double calculateFinalGrade(double exam, double internal) {
        return exam * 0.6 + internal * 0.4;
    }

    public boolean meetsPrerequisites(Set<String> completed) {
        return requiredCourse == null || completed.contains(requiredCourse);
    }
}

final class LabCourse extends Course implements Registerable, Assessable {
    LabCourse(String code, String title, int maxSeats) {
        super(code, title, maxSeats);
    }

    public boolean registerStudent(String studentId) {
        if (seatsRemaining() <= 0) return false;
        enrolled.add(studentId);
        return true;
    }

    public double calculateFinalGrade(double labExam, double weeklyRecords) {
        return labExam * 0.5 + weeklyRecords * 0.5;
    }
}

final class ElectiveCourse extends Course implements Registerable, Assessable {
    ElectiveCourse(String code, String title, int maxSeats) {
        super(code, title, maxSeats);
    }

    public boolean registerStudent(String studentId) {
        if (seatsRemaining() <= 0) return false;
        enrolled.add(studentId);
        return true;
    }

    public double calculateFinalGrade(double project, double quiz) {
        return project * 0.7 + quiz * 0.3;
    }
}

// ResearchCourse is NOT Assessable by standard exam/quiz formulas -> ISP protects it!
final class ResearchCourse extends Course implements PrerequisiteCheckable {
    ResearchCourse(String code, String title) {
        super(code, title, 5);
    }

    public boolean meetsPrerequisites(Set<String> completed) {
        return completed.contains("RM-101");
    }
}

public class CaseStudy3_CourseRegistration {

    // Q4: Closed contract helper using sealed Course hierarchy
    static String describeCourse(Course c) {
        if (c instanceof RegularCourse) return c.code() + " (Regular Lecture)";
        if (c instanceof LabCourse) return c.code() + " (Hands-on Lab)";
        if (c instanceof ElectiveCourse) return c.code() + " (Open Elective)";
        if (c instanceof ResearchCourse) return c.code() + " (Thesis/Research)";
        throw new AssertionError("Impossible due to sealed permits");
    }

    public static void main(String[] args) {
        System.out.println("=== Co2 Case Study 3: University Course Registration ===");

        RegularCourse aoop = new RegularCourse("CS-202", "AOOP with Java", 60, "CS-101");
        LabCourse aoopLab = new LabCourse("CS-202L", "Java Lab", 30);
        ElectiveCourse uiUx = new ElectiveCourse("EL-301", "UI Design", 40);
        ResearchCourse thesis = new ResearchCourse("RS-499", "Honors Research");

        // Q3: Unit testing a tiny ISP role interface directly with a lambda (no bloated setup!)
        PrerequisiteCheckable testStub = done -> done.contains("CS-101");
        System.out.println("Q3 ISP Unit Test (lambda stub): " + testStub.meetsPrerequisites(Set.of("CS-101")));

        Set<String> studentHistory = Set.of("CS-101", "RM-101");
        if (aoop.meetsPrerequisites(studentHistory)) {
            aoop.registerStudent("STU-2026");
        }
        aoopLab.registerStudent("STU-2026");

        System.out.println("Q4 Sealed hierarchy -> " + describeCourse(aoop) + ", " + describeCourse(thesis));
        System.out.println("Grade in AOOP: " + aoop.calculateFinalGrade(85, 90));
        System.out.println("Elective seats left: " + uiUx.seatsRemaining());
    }
}
