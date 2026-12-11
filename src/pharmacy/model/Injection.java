package pharmacy.model;

import java.time.LocalDate;

/**
 * An injection. price = price of one vial, extraValue = dose in mg.
 * A fixed RM 2.00 handling fee is added because injections need sterile handling.
 */
public class Injection extends Medicine {

    public static final double HANDLING_FEE = 2.00;

    public Injection(int id, String name, double price, int quantity,
                     LocalDate expiryDate, double doseMg) {
        super(id, name, price, quantity, expiryDate, doseMg);
    }

    @Override
    public double calculatePrice() {
        return getPrice() + HANDLING_FEE;
    }

    @Override
    public String getStorageInstruction() {
        return "Keep refrigerated at 2 to 8 C. Do not freeze. Use only sterile equipment.";
    }

    @Override
    public String getType() {
        return "INJECTION";
    }

    @Override
    public String getExtraLabel() {
        return "Dose (mg)";
    }

    /** Injections are never sold over the counter: a doctor must prescribe them. */
    @Override
    public boolean requiresPrescription() {
        return true;
    }
}
