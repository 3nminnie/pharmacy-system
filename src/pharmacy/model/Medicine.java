package pharmacy.model;

import java.time.LocalDate;

/**
 * Abstract parent class for all medicines.
 * Tablet, Syrup and Injection extend it and each one works out its
 * price and storage instruction in its own way (polymorphism).
 *
 * extraValue means something different for each type:
 *   Tablet    = tablets per strip
 *   Syrup     = volume in ml
 *   Injection = dose in mg
 */
public abstract class Medicine implements Expirable {

    private int id;
    private String name;
    private double price;
    private int quantity;
    private LocalDate expiryDate;
    private double extraValue;

    public Medicine(int id, String name, double price, int quantity,
                    LocalDate expiryDate, double extraValue) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.expiryDate = expiryDate;
        this.extraValue = extraValue;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    @Override
    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public double getExtraValue() {
        return extraValue;
    }

    public void setExtraValue(double extraValue) {
        this.extraValue = extraValue;
    }

    @Override
    public boolean isExpired() {
        return expiryDate != null && expiryDate.isBefore(LocalDate.now());
    }

    @Override
    public long daysToExpiry() {
        if (expiryDate == null) {
            return Long.MAX_VALUE;
        }
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }

    /** The price the customer pays for ONE unit sold. Each type works it out differently. */
    public abstract double calculatePrice();

    /** How this medicine must be stored. Each type has its own advice. */
    public abstract String getStorageInstruction();

    /** "TABLET", "SYRUP" or "INJECTION". This is the text saved in the database. */
    public abstract String getType();

    /** What extraValue means for this type, e.g. "Tablets per strip". */
    public abstract String getExtraLabel();

    /**
     * True if this medicine may only be sold with a doctor's prescription.
     * Most medicines can be sold over the counter; a subclass changes this when needed.
     */
    public boolean requiresPrescription() {
        return false;
    }

    @Override
    public String toString() {
        return name + " (" + getType() + ")";
    }
}
