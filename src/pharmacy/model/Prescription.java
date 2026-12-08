package pharmacy.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A prescription. It owns its items (composition): if the prescription is
 * deleted, its items are deleted too.
 */
public class Prescription {

    private int id;
    private Customer customer;
    private Pharmacist pharmacist;
    private LocalDateTime dateIssued;
    private List<PrescriptionItem> items = new ArrayList<PrescriptionItem>();

    // Used when a new prescription is created on screen
    public Prescription(Customer customer, Pharmacist pharmacist) {
        this(0, customer, pharmacist, LocalDateTime.now());
    }

    // Used when a prescription is loaded from the database
    public Prescription(int id, Customer customer, Pharmacist pharmacist, LocalDateTime dateIssued) {
        this.id = id;
        this.customer = customer;
        this.pharmacist = pharmacist;
        this.dateIssued = dateIssued;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Pharmacist getPharmacist() {
        return pharmacist;
    }

    public LocalDateTime getDateIssued() {
        return dateIssued;
    }

    public List<PrescriptionItem> getItems() {
        return items;
    }

    public void addItem(PrescriptionItem item) {
        items.add(item);
    }

    public double getTotal() {
        double total = 0;
        for (PrescriptionItem item : items) {
            total = total + item.getSubtotal();
        }
        return total;
    }
}
