package pharmacy.service;

import pharmacy.model.Bill;
import pharmacy.model.Payment;
import pharmacy.model.PrescriptionItem;

import java.time.format.DateTimeFormatter;

/** Builds the receipt text (monospace, 42 characters wide) from a saved bill. */
public class ReceiptService {

    private static final int WIDTH = 42;

    public String build(Bill bill) {
        StringBuilder sb = new StringBuilder();
        sb.append(center("+  H S L A   P H A R M A C Y  +")).append("\n");
        sb.append(center("Stock & Prescription System")).append("\n");
        sb.append(center("OFFICIAL RECEIPT")).append("\n");
        sb.append(line('=')).append("\n");
        sb.append("Receipt : ").append(bill.getReceiptNo()).append("\n");
        if (bill.getPaidAt() != null) {
            sb.append("Date    : ").append(bill.getPaidAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).append("\n");
        }
        sb.append("Cashier : ").append(bill.getPrescription().getPharmacist().getName()).append("\n");
        sb.append("Customer: ").append(bill.getPrescription().getCustomer().getName()).append("\n");
        if (bill.getPrescription().hasDoctor()) {
            sb.append("Doctor  : ").append(bill.getPrescription().getDoctorName()).append("\n");
        }
        sb.append(line('-')).append("\n");
        sb.append(String.format("%-18s %4s %8s %8s", "Item", "Qty", "Price", "Amount")).append("\n");
        sb.append(line('-')).append("\n");

        for (PrescriptionItem item : bill.getPrescription().getItems()) {
            String name = item.getMedicine().getName();
            if (name.length() > 18) {
                name = name.substring(0, 18);
            }
            sb.append(String.format("%-18s %4d %8.2f %8.2f", name, item.getQuantity(),
                    item.getUnitPrice(), item.getSubtotal())).append("\n");
        }

        sb.append(line('-')).append("\n");
        sb.append(money("Subtotal", bill.getSubtotal())).append("\n");
        if (bill.getDiscountAmount() > 0) {
            String label = "Discount";
            if (Bill.DISCOUNT_PERCENT.equals(bill.getDiscountType())) {
                label = "Discount (" + trim(bill.getDiscountValue()) + "%)";
            }
            sb.append(money(label, -bill.getDiscountAmount())).append("\n");
        }
        if (bill.getTaxRate() > 0) {
            sb.append(money("Tax (" + trim(bill.getTaxRate()) + "%)", bill.getTaxAmount())).append("\n");
        }
        sb.append(line('=')).append("\n");
        sb.append(money("TOTAL", bill.getTotal())).append("\n");
        sb.append(line('=')).append("\n");

        Payment payment = bill.getPayment();
        if (payment != null) {
            sb.append("Payment : ").append(payment.getMethodName()).append("\n");
            if (payment.getReference() != null && !payment.getReference().equals("")) {
                sb.append("Ref     : ").append(payment.getReference()).append("\n");
            }
            sb.append(money("Paid", payment.getAmountPaid(bill.getTotal()))).append("\n");
            double change = payment.getChange(bill.getTotal());
            if (change > 0) {
                sb.append(money("Change", change)).append("\n");
            }
        }
        sb.append(line('-')).append("\n");
        sb.append(center("Thank you. Get well soon!")).append("\n");
        return sb.toString();
    }

    private String money(String label, double amount) {
        String value = String.format("RM %.2f", amount);
        int spaces = WIDTH - label.length() - value.length();
        if (spaces < 1) {
            spaces = 1;
        }
        StringBuilder sb = new StringBuilder(label);
        for (int i = 0; i < spaces; i++) {
            sb.append(' ');
        }
        return sb.append(value).toString();
    }

    private String center(String text) {
        int pad = (WIDTH - text.length()) / 2;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pad; i++) {
            sb.append(' ');
        }
        return sb.append(text).toString();
    }

    private String line(char c) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < WIDTH; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    private String trim(double v) {
        if (v == Math.floor(v)) {
            return String.valueOf((int) v);
        }
        return String.valueOf(v);
    }
}
