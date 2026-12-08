package pharmacy.model;

/**
 * One line of a prescription: a medicine and how many units are dispensed.
 */
public class PrescriptionItem {

    private Medicine medicine;
    private int quantity;

    public PrescriptionItem(Medicine medicine, int quantity) {
        this.medicine = medicine;
        this.quantity = quantity;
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
        return medicine.calculatePrice() * quantity;
    }
}
