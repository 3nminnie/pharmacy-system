package pharmacy.model;

import java.time.LocalDate;

/**
 * A tablet. price = price of one tablet, extraValue = tablets per strip.
 * One unit sold is one strip.
 */
public class Tablet extends Medicine {

    public Tablet(int id, String name, double price, int quantity,
                  LocalDate expiryDate, double tabletsPerStrip) {
        super(id, name, price, quantity, expiryDate, tabletsPerStrip);
    }

    @Override
    public double calculatePrice() {
        if (getExtraValue() <= 0) {
            return getPrice();
        }
        return getPrice() * getExtraValue();
    }

    @Override
    public String getStorageInstruction() {
        return "Store in a cool, dry place below 30 C. Keep away from sunlight.";
    }

    @Override
    public String getType() {
        return "TABLET";
    }

    @Override
    public String getExtraLabel() {
        return "Tablets per strip";
    }
}
