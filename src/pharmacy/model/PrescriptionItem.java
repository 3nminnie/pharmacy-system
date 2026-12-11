package pharmacy.model;

/**
 * One line of a prescription: a medicine and how many units are dispensed.
 */
public class PrescriptionItem {

    private Medicine medicine;
    private int quantity;
    private double unitPrice;   // the price when it was sold, so old bills never change

    public PrescriptionItem(Medicine medicine, int quantity) {
        this.medicine = medicine;
        this.quantity = quantity;
        this.unitPrice = medicine.calculatePrice();
    }

    // Used when an item is loaded from the database
    public PrescriptionItem(Medicine medicine, int quantity, double unitPrice) {
        this.medicine = medicine;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public Medicine getMedicine() {
        return medicine;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getSubtotal() {
        return unitPrice * quantity;
    }
}
