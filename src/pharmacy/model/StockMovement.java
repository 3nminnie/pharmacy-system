package pharmacy.model;

import java.time.LocalDateTime;

/**
 * One change to the stock of a medicine: a delivery came in, medicine was sold,
 * or stock was written off (expired or damaged). Together they explain why the
 * stock is what it is.
 */
public class StockMovement {

    public static final String OPENING = "OPENING";      // first stock when the medicine was added
    public static final String STOCK_IN = "STOCK_IN";    // delivery from a supplier
    public static final String DISPENSE = "DISPENSE";    // sold to a customer
    public static final String WRITE_OFF = "WRITE_OFF";  // expired, damaged or lost

    private int id;
    private int medicineId;
    private String medicineName;
    private String type;
    private int quantityChange;      // + for stock in, - for stock out
    private Integer supplierId;      // only for STOCK_IN, otherwise null
    private String supplierName;
    private String reference;        // invoice number, receipt number or reason
    private String username;
    private LocalDateTime createdAt;

    public StockMovement(int medicineId, String type, int quantityChange,
                         Integer supplierId, String reference, String username) {
        this.medicineId = medicineId;
        this.type = type;
        this.quantityChange = quantityChange;
        this.supplierId = supplierId;
        this.reference = reference == null ? "" : reference.trim();
        this.username = username == null ? "?" : username;
        this.createdAt = LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public void setMedicineName(String medicineName) {
        this.medicineName = medicineName;
    }

    public String getType() {
        return type;
    }

    /** Text shown on screen, for example "Stock in". */
    public String getTypeName() {
        if (STOCK_IN.equals(type)) {
            return "Stock in";
        } else if (DISPENSE.equals(type)) {
            return "Sold";
        } else if (WRITE_OFF.equals(type)) {
            return "Write-off";
        } else if (OPENING.equals(type)) {
            return "Opening stock";
        }
        return type;
    }

    public int getQuantityChange() {
        return quantityChange;
    }

    public Integer getSupplierId() {
        return supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public String getReference() {
        return reference;
    }

    public String getUsername() {
        return username;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
