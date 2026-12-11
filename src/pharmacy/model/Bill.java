package pharmacy.model;

import java.time.LocalDateTime;

/**
 * The bill of one prescription: items, discount, tax, total and the payment.
 * The bill has a prescription and one payment.
 */
public class Bill {

    public static final String DISCOUNT_NONE = "NONE";
    public static final String DISCOUNT_PERCENT = "PERCENT";
    public static final String DISCOUNT_AMOUNT = "AMOUNT";

    private int id;
    private Prescription prescription;
    private String receiptNo = "";
    private String discountType = DISCOUNT_NONE;
    private double discountValue;      // the percent or the amount the cashier typed
    private double taxRate;            // percent, for example 6
    private Payment payment;
    private LocalDateTime paidAt;

    private double subtotal;
    private double discountAmount;
    private double taxAmount;
    private double total;

    public Bill(Prescription prescription, String discountType, double discountValue, double taxRate) {
        this.prescription = prescription;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.taxRate = taxRate;
        calculate();
    }

    /** Works out subtotal, discount, tax and total. All amounts are rounded to 2 decimal places. */
    public void calculate() {
        subtotal = round2(prescription.getTotal());

        if (DISCOUNT_PERCENT.equals(discountType)) {
            discountAmount = round2(subtotal * discountValue / 100.0);
        } else if (DISCOUNT_AMOUNT.equals(discountType)) {
            discountAmount = round2(discountValue);
        } else {
            discountAmount = 0;
        }
        if (discountAmount > subtotal) {
            discountAmount = subtotal;
        }

        double taxable = round2(subtotal - discountAmount);
        taxAmount = round2(taxable * taxRate / 100.0);
        total = round2(taxable + taxAmount);
    }

    /**
     * Rounds money to 2 decimal places, half up (1.005 -> 1.01).
     * BigDecimal is used because Math.round(1.005 * 100) gives 100, not 101:
     * 1.005 cannot be stored exactly as a double.
     */
    public static double round2(double value) {
        return java.math.BigDecimal.valueOf(value)
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .doubleValue();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Prescription getPrescription() {
        return prescription;
    }

    public String getReceiptNo() {
        return receiptNo;
    }

    public void setReceiptNo(String receiptNo) {
        this.receiptNo = receiptNo;
    }

    public String getDiscountType() {
        return discountType;
    }

    public double getDiscountValue() {
        return discountValue;
    }

    public double getTaxRate() {
        return taxRate;
    }

    public Payment getPayment() {
        return payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public double getTaxAmount() {
        return taxAmount;
    }

    public double getTotal() {
        return total;
    }

    /** Used when a bill is loaded from the database: the saved amounts are kept as they were. */
    public void setSavedAmounts(double subtotal, double discountAmount, double taxAmount, double total) {
        this.subtotal = subtotal;
        this.discountAmount = discountAmount;
        this.taxAmount = taxAmount;
        this.total = total;
    }
}
