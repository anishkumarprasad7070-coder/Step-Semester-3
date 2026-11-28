import java.io.PrintStream;
import java.util.*;

/*
 * Question 5: The Campus Canteen Smart Card
 *
 * SmartCard 1 ---- * Transaction   (immutable ledger, only the card can add to it)
 * SmartCard * ---- 1 PricingPlan   (DayScholar / Hosteller / Staff)
 * SmartCard 1 ---- * Purchase      (remembers the exact amount charged + refunded flag)
 * Card state: ACTIVE <-> BLOCKED.
 *
 * Invariant "balance = sum of transactions": the balance is NOT stored, it is DERIVED
 * by summing the ledger, so it cannot drift. Money is kept in paise (long) to avoid
 * floating-point error. Every operation either appends a transaction or throws.
 */

interface PricingPlan {
    String name();
    long price(long fullPaise);
}

class DayScholarPlan implements PricingPlan {
    public String name() { return "Day Scholar"; }
    public long price(long p) { return p; }
}

class HostellerPlan implements PricingPlan {
    public String name() { return "Hosteller"; }
    public long price(long p) { return Math.round(p * 0.90); }
}

class StaffPlan implements PricingPlan {
    public String name() { return "Staff"; }
    public long price(long p) { return Math.round(p * 0.80); }
}

class Transaction {
    final long amountPaise;     // + credit, - debit
    final String description;

    Transaction(long amountPaise, String description) {
        this.amountPaise = amountPaise;
        this.description = description;
    }
}

class Purchase {
    final String item;
    final long chargedPaise;
    boolean refunded;

    Purchase(String item, long chargedPaise) {
        this.item = item;
        this.chargedPaise = chargedPaise;
    }
}

class SmartCard {
    static final long MIN_TOPUP = 10000;       // Rs 100
    static final long MAX_BALANCE = 500000;    // Rs 5,000

    final String id;
    private final PricingPlan plan;
    private boolean blocked;
    private final List<Transaction> ledger = new ArrayList<>();
    private final List<Purchase> purchases = new ArrayList<>();

    SmartCard(String id, PricingPlan plan) {
        this.id = id;
        this.plan = plan;
    }

    static String rupees(long paise) {
        return String.format(Locale.US, "%.2f", paise / 100.0);
    }

    long balance() {
        long sum = 0;
        for (Transaction t : ledger) sum += t.amountPaise;
        return sum;
    }

    void topUp(long paise) {
        if (blocked) throw new IllegalStateException("Card " + id + " is blocked.");
        if (paise < MIN_TOPUP) throw new IllegalArgumentException("Minimum top-up is ₹100.00.");
        if (balance() + paise > MAX_BALANCE)
            throw new IllegalArgumentException("Balance cannot exceed ₹5,000.00.");
        ledger.add(new Transaction(paise, "Top-up"));
    }

    long purchase(String item, long fullPaise) {
        if (blocked) throw new IllegalStateException("Card " + id + " is blocked.");
        long price = plan.price(fullPaise);
        if (price > balance())
            throw new IllegalArgumentException("Insufficient balance (required ₹" + rupees(price)
                    + ", available ₹" + rupees(balance()) + ")");
        ledger.add(new Transaction(-price, "Purchase: " + item));
        purchases.add(new Purchase(item, price));
        return price;
    }

    long refund(String item) {
        Purchase target = null;
        for (Purchase p : purchases) {
            if (p.item.equals(item)) {
                if (!p.refunded) { target = p; break; }
                if (target == null) target = p;      // remember a refunded match for the message
            }
        }
        if (target == null) throw new IllegalArgumentException("No purchase found for " + item + ".");
        if (target.refunded) throw new IllegalStateException(item + " has already been refunded.");
        target.refunded = true;
        ledger.add(new Transaction(target.chargedPaise, "Refund: " + item));
        return target.chargedPaise;
    }

    void block() { blocked = true; }
    void unblock() { blocked = false; }

    String miniStatement() {
        StringBuilder sb = new StringBuilder("Mini-statement for " + id + ": ");
        for (int i = 0; i < ledger.size(); i++) {
            long a = ledger.get(i).amountPaise;
            if (i > 0) sb.append(", ");
            sb.append(a >= 0 ? "+" : "-").append(rupees(Math.abs(a)));
        }
        sb.append(" = ₹").append(rupees(balance()));
        return sb.toString();
    }
}

public class Q5_CampusCanteenSmartCard {
    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        SmartCard card = new SmartCard("C-2045", new HostellerPlan());

        try {
            card.topUp(50000);
            System.out.println("C-2045 topped up with ₹500.00. Balance: ₹" + SmartCard.rupees(card.balance()) + ".");
        } catch (RuntimeException e) {
            System.out.println("Top-up failed: " + e.getMessage());
        }
        buy(card, "Veg Thali", 12000);
        buy(card, "Cold Coffee", 6000);
        buy(card, "Items worth ₹400", 40000);
        try {
            long r = card.refund("Veg Thali");
            System.out.println("Refund of ₹" + SmartCard.rupees(r) + " for Veg Thali processed. Balance: ₹"
                    + SmartCard.rupees(card.balance()) + ".");
        } catch (RuntimeException e) {
            System.out.println("Refund rejected: " + e.getMessage());
        }
        try {
            card.refund("Veg Thali");
        } catch (RuntimeException e) {
            System.out.println("Refund rejected: " + e.getMessage());
        }
        System.out.println(card.miniStatement());
    }

    static void buy(SmartCard card, String item, long fullPaise) {
        try {
            long paid = card.purchase(item, fullPaise);
            System.out.println(item + " purchased for ₹" + SmartCard.rupees(paid) + ". Balance: ₹"
                    + SmartCard.rupees(card.balance()) + ".");
        } catch (RuntimeException e) {
            System.out.println("Purchase failed: " + e.getMessage() + ".");
        }
    }
}
