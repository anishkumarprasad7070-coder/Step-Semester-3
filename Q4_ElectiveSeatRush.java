import java.io.PrintStream;
import java.util.*;

/*
 * Question 4: The Elective Seat Rush
 *
 * Student  * ---- * Elective   (via enrollment; an elective holds at most `capacity` students)
 * Elective 1 ---- 0..1 waitlist queue (private, FIFO)
 * Student  * ---- 1 CreditPolicy (Regular 24, Honors 28, Exchange 20)
 * EnrollmentService runs enroll / drop workflows.
 *
 * Elective invariants: enrolled.size() <= capacity; no student enrolled or waitlisted twice.
 * Drop + promote is one operation inside Elective, so it is always consistent.
 * New student type = new CreditPolicy class; the workflow does not change.
 */

interface CreditPolicy {
    String name();
    int limit();
}

class RegularPolicy implements CreditPolicy {
    public String name() { return "Regular"; }
    public int limit() { return 24; }
}

class HonorsPolicy implements CreditPolicy {
    public String name() { return "Honors"; }
    public int limit() { return 28; }
}

class ExchangePolicy implements CreditPolicy {
    public String name() { return "Exchange"; }
    public int limit() { return 20; }
}

class Student {
    final String name;
    final CreditPolicy policy;
    private int credits;

    Student(String name, CreditPolicy policy, int credits) {
        this.name = name;
        this.policy = policy;
        this.credits = credits;
    }

    int credits() { return credits; }
    boolean canTake(int extra) { return credits + extra <= policy.limit(); }
    void addCredits(int c) { credits += c; }
    void removeCredits(int c) { credits -= c; }
}

class Elective {
    final String name;
    final int credits;
    final int capacity;
    private final List<Student> enrolled = new ArrayList<>();
    private final Queue<Student> waitlist = new LinkedList<>();

    Elective(String name, int credits, int capacity) {
        this.name = name;
        this.credits = credits;
        this.capacity = capacity;
    }

    boolean isFull() { return enrolled.size() >= capacity; }
    boolean isEnrolled(Student s) { return enrolled.contains(s); }
    boolean isWaitlisted(Student s) { return waitlist.contains(s); }

    void admit(Student s) {
        if (isFull()) throw new IllegalStateException(name + " is full.");
        enrolled.add(s);
        s.addCredits(credits);
    }

    int addToWaitlist(Student s) {
        waitlist.add(s);
        return waitlist.size();
    }

    /** Removes a student; if they held a seat, promotes the first eligible waitlisted student. */
    Student drop(Student s) {
        if (waitlist.remove(s)) return null;
        if (!enrolled.remove(s)) throw new IllegalStateException(s.name + " is not enrolled in " + name + ".");
        s.removeCredits(credits);
        Iterator<Student> it = waitlist.iterator();
        while (it.hasNext()) {
            Student w = it.next();
            if (w.canTake(credits)) {       // credit limit re-checked on promotion
                it.remove();
                admit(w);
                return w;
            }
        }
        return null;
    }
}

class EnrollmentService {
    void enroll(Student s, Elective e) {
        if (e.isEnrolled(s)) {
            System.out.println("Enrollment failed: " + s.name + " is already enrolled in " + e.name + ".");
            return;
        }
        if (e.isWaitlisted(s)) {
            System.out.println("Enrollment failed: " + s.name + " is already on the waitlist for " + e.name + ".");
            return;
        }
        if (!s.canTake(e.credits)) {       // credit limit is checked BEFORE seat availability
            System.out.println("Enrollment failed: " + s.name + " would exceed the " + s.policy.name()
                    + " credit limit (" + (s.credits() + e.credits) + "/" + s.policy.limit() + ").");
            return;
        }
        if (e.isFull()) {
            System.out.println(e.name + " is full.");
            int pos = e.addToWaitlist(s);
            System.out.println(s.name + " added to waitlist (position " + pos + ").");
            return;
        }
        e.admit(s);
        System.out.println(s.name + " enrolled in " + e.name + " (credits: " + s.credits() + "/" + s.policy.limit() + ").");
    }

    void drop(Student s, Elective e) {
        try {
            Student promoted = e.drop(s);
            System.out.println(s.name + " dropped " + e.name + " (credits: " + s.credits() + "/" + s.policy.limit() + ").");
            if (promoted != null)
                System.out.println(promoted.name + " promoted from waitlist and enrolled in " + e.name
                        + " (credits: " + promoted.credits() + "/" + promoted.policy.limit() + ").");
        } catch (IllegalStateException ex) {
            System.out.println("Drop failed: " + ex.getMessage());
        }
    }
}

public class Q4_ElectiveSeatRush {
    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        EnrollmentService service = new EnrollmentService();
        Elective cloud = new Elective("Cloud Computing", 4, 2);

        Student asha = new Student("Asha", new RegularPolicy(), 20);
        Student ravi = new Student("Ravi", new HonorsPolicy(), 22);
        Student neha = new Student("Neha", new ExchangePolicy(), 12);
        Student kiran = new Student("Kiran", new RegularPolicy(), 22);

        service.enroll(asha, cloud);
        service.enroll(ravi, cloud);
        service.enroll(neha, cloud);
        service.enroll(kiran, cloud);
        service.drop(asha, cloud);
    }
}
