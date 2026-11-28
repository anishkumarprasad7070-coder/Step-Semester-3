import java.io.PrintStream;
import java.util.*;

/*
 * Question 2: The SwiftShip Parcel Tracker
 *
 * Customer 1 ---- * Parcel        Parcel * ---- 1 ShippingType (interface)
 * Parcel   1 ---- * NotificationChannel (interface: SmsChannel, EmailChannel)
 * ParcelService coordinates booking / status updates / cancellation.
 *
 * FragileShipping reuses the Standard rule by COMPOSITION (wraps a StandardShipping),
 * so it never depends on how Standard is implemented internally.
 * Allowed transitions live inside Parcel, so no outside code can set an invalid status.
 */

interface ShippingType {
    String name();
    double charge(double weightKg);
}

class StandardShipping implements ShippingType {
    public String name() { return "Standard"; }
    public double charge(double kg) { return 40 + 10 * kg; }
}

class ExpressShipping implements ShippingType {
    public String name() { return "Express"; }
    public double charge(double kg) { return 80 + 15 * kg; }
}

class FragileShipping implements ShippingType {
    private final ShippingType base = new StandardShipping();
    public String name() { return "Fragile"; }
    public double charge(double kg) { return base.charge(kg) + 50; }
}

interface NotificationChannel {
    void notify(String parcelId, Parcel.Status status);
}

class SmsChannel implements NotificationChannel {
    public void notify(String id, Parcel.Status s) {
        System.out.println("[SMS] " + id + " is now " + s + ".");
    }
}

class EmailChannel implements NotificationChannel {
    public void notify(String id, Parcel.Status s) {
        System.out.println("[Email] " + id + " is now " + s + ".");
    }
}

class Customer {
    final String name;
    final List<Parcel> parcels = new ArrayList<>();

    Customer(String name) { this.name = name; }
}

class Parcel {
    enum Status { BOOKED, PICKED_UP, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, CANCELLED }

    final String id;
    final double weightKg;
    final ShippingType type;
    private Status status = Status.BOOKED;
    private final List<NotificationChannel> channels = new ArrayList<>();

    Parcel(String id, double weightKg, ShippingType type) {
        this.id = id;
        this.weightKg = weightKg;
        this.type = type;
    }

    Status getStatus() { return status; }

    double charge() { return type.charge(weightKg); }

    void subscribe(NotificationChannel c) { channels.add(c); }

    void notifyAllChannels() {
        for (NotificationChannel c : channels) c.notify(id, status);
    }

    // Only the immediate next status is allowed (no skipping, no going back).
    void moveTo(Status target) {
        boolean allowed = status != Status.CANCELLED && status != Status.DELIVERED
                && target != Status.CANCELLED
                && target.ordinal() == status.ordinal() + 1;
        if (!allowed)
            throw new IllegalStateException("Invalid transition: " + status + " → " + target + " is not allowed.");
        status = target;
        notifyAllChannels();
    }

    void cancel() {
        if (status != Status.BOOKED)
            throw new IllegalStateException(id + " can be cancelled only while BOOKED.");
        status = Status.CANCELLED;
        notifyAllChannels();
    }
}

class ParcelService {
    private final Map<String, Parcel> parcels = new HashMap<>();

    Parcel book(Customer c, String id, ShippingType type, double kg, NotificationChannel... channels) {
        if (parcels.containsKey(id)) throw new IllegalArgumentException("Parcel " + id + " already exists.");
        Parcel p = new Parcel(id, kg, type);
        for (NotificationChannel ch : channels) p.subscribe(ch);
        parcels.put(id, p);
        c.parcels.add(p);
        return p;
    }

    void updateStatus(String id, Parcel.Status target) { get(id).moveTo(target); }

    void cancel(String id) { get(id).cancel(); }

    private Parcel get(String id) {
        Parcel p = parcels.get(id);
        if (p == null) throw new IllegalArgumentException("Unknown parcel " + id + ".");
        return p;
    }
}

public class Q2_SwiftShipParcelTracker {
    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        ParcelService service = new ParcelService();
        Customer customer = new Customer("Customer");

        Parcel p = service.book(customer, "P101", new ExpressShipping(), 2, new SmsChannel(), new EmailChannel());
        System.out.println("Parcel P101 booked (" + p.type.name() + ", 2 kg).");
        System.out.printf(Locale.US, "Charge: ₹%.2f.%n", p.charge());
        p.notifyAllChannels();

        service.updateStatus("P101", Parcel.Status.PICKED_UP);
        try {
            service.cancel("P101");
        } catch (RuntimeException e) {
            System.out.println("Cancellation failed: " + e.getMessage());
        }
        service.updateStatus("P101", Parcel.Status.IN_TRANSIT);
        try {
            service.updateStatus("P101", Parcel.Status.DELIVERED);
        } catch (RuntimeException e) {
            System.out.println(e.getMessage());
        }
    }
}
