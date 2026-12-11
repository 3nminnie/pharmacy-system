package pharmacy.dao;

import pharmacy.model.Bill;
import pharmacy.model.Payment;
import pharmacy.model.Prescription;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Saves and loads bills (the bill table). */
public class BillDAO {

    // CREATE: uses the connection passed in so it can be part of the checkout transaction
    public void insert(Connection conn, Bill bill) throws SQLException {
        String sql = "INSERT INTO bill (prescription_id, receipt_no, subtotal, discount_type, discount_value, "
                + "discount_amount, tax_rate, tax_amount, total, payment_method, reference, amount_paid, "
                + "change_given, paid_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Payment payment = bill.getPayment();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bill.getPrescription().getId());
            ps.setString(2, bill.getReceiptNo());
            ps.setDouble(3, bill.getSubtotal());
            ps.setString(4, bill.getDiscountType());
            ps.setDouble(5, bill.getDiscountValue());
            ps.setDouble(6, bill.getDiscountAmount());
            ps.setDouble(7, bill.getTaxRate());
            ps.setDouble(8, bill.getTaxAmount());
            ps.setDouble(9, bill.getTotal());
            ps.setString(10, payment.getMethodCode());
            ps.setString(11, payment.getReference());
            ps.setDouble(12, payment.getAmountPaid(bill.getTotal()));
            ps.setDouble(13, payment.getChange(bill.getTotal()));
            ps.setTimestamp(14, Timestamp.valueOf(bill.getPaidAt()));
            ps.executeUpdate();
        }
    }

    // READ: every bill, newest first. Each bill has its prescription (customer, cashier, items).
    public List<Bill> findAll() throws SQLException {
        Map<Integer, Prescription> prescriptions = new HashMap<Integer, Prescription>();
        for (Prescription p : new PrescriptionDAO().findAll()) {
            prescriptions.put(p.getId(), p);
        }

        List<Bill> list = new ArrayList<Bill>();
        String sql = "SELECT * FROM bill ORDER BY paid_at DESC, id DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Prescription p = prescriptions.get(rs.getInt("prescription_id"));
                if (p == null) {
                    continue;
                }
                Bill bill = new Bill(p, rs.getString("discount_type"),
                        rs.getDouble("discount_value"), rs.getDouble("tax_rate"));
                bill.setId(rs.getInt("id"));
                bill.setReceiptNo(rs.getString("receipt_no"));
                bill.setSavedAmounts(rs.getDouble("subtotal"), rs.getDouble("discount_amount"),
                        rs.getDouble("tax_amount"), rs.getDouble("total"));
                bill.setPayment(Payment.create(rs.getString("payment_method"),
                        rs.getDouble("amount_paid"), rs.getString("reference")));
                bill.setPaidAt(rs.getTimestamp("paid_at").toLocalDateTime());
                list.add(bill);
            }
        }
        return list;
    }

    // READ: the bill of one prescription (null if it has none)
    public Bill findByPrescriptionId(int prescriptionId) throws SQLException {
        for (Bill b : findAll()) {
            if (b.getPrescription().getId() == prescriptionId) {
                return b;
            }
        }
        return null;
    }
}
