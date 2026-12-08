package pharmacy.model;

import java.time.LocalDate;

/**
 * A syrup. price = price of one bottle, extraValue = volume in ml.
 */
public class Syrup extends Medicine {

    public Syrup(int id, String name, double price, int quantity,
                 LocalDate expiryDate, double volumeMl) {
        super(id, name, price, quantity, expiryDate, volumeMl);
    }

    @Override
    public double calculatePrice() {
        return getPrice();
    }

    @Override
    public String getStorageInstruction() {
        return "Store below 25 C. Keep the bottle closed. Use within 30 days after opening.";
    }

    @Override
    public String getType() {
        return "SYRUP";
    }

    @Override
    public String getExtraLabel() {
        return "Volume (ml)";
    }
}
