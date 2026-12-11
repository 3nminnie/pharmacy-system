package pharmacy.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import pharmacy.model.Customer;
import pharmacy.model.Pharmacist;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;

public class PrescriptionDAO {

    public PrescriptionDAO() {
    }

    // READ: all prescriptions, each one with its customer, pharmacist and items
    public List<Prescription> findAll() throws SQLException {
        List<Prescription> list = new ArrayList<Prescription>();

        String sql = "SELECT p.id, p.date_issued, p.doctor_name, "
                + "c.id AS c_id, c.name AS c_name, c.phone AS c_phone, c.allergies AS c_allergies, "
                + "ph.id AS ph_id, ph.name AS ph_name, ph.phone AS ph_phone, "
                + "ph.username, ph.password_hash, ph.role "
                + "FROM prescription p "
                + "JOIN customer c ON p.customer_id = c.id "
                + "JOIN pharmacist ph ON p.pharmacist_id = ph.id "
                + "ORDER BY p.id";

        try (Connection conn = DBConnection.getConnection()) {

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    Customer customer = new Customer(
                            rs.getInt("c_id"),
                            rs.getString("c_name"),
                            rs.getString("c_phone"),
                            rs.getString("c_allergies"));
                    Pharmacist pharmacist = new Pharmacist(
                            rs.getInt("ph_id"),
                            rs.getString("ph_name"),
                            rs.getString("ph_phone"),
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            rs.getString("role"));
                    Prescription p = new Prescription(
                            rs.getInt("id"),
                            customer,
                            pharmacist,
                            rs.getTimestamp("date_issued").toLocalDateTime());
                    p.setDoctorName(rs.getString("doctor_name"));
                    list.add(p);
                }
            }

            // Now load the items of each prescription
            for (Prescription p : list) {
                loadItems(conn, p);
            }
        }
        return list;
    }

    // READ: the prescription history of one customer
    public List<Prescription> findByCustomerId(int customerId) throws SQLException {
        List<Prescription> result = new ArrayList<Prescription>();
        for (Prescription p : findAll()) {
            if (p.getCustomer().getId() == customerId) {
                result.add(p);
            }
        }
        return result;
    }

    private void loadItems(Connection conn, Prescription p) throws SQLException {
        String sql = "SELECT pi.quantity AS item_qty, pi.unit_price AS item_price, "
                + "m.id, m.name, m.price, m.quantity, m.expiry_date, m.type, m.extra_value "
                + "FROM prescription_item pi "
                + "JOIN medicine m ON pi.medicine_id = m.id "
                + "WHERE pi.prescription_id = ? ORDER BY pi.id";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, p.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    p.addItem(new PrescriptionItem(MedicineDAO.readRow(rs), rs.getInt("item_qty"),
                            rs.getDouble("item_price")));
                }
            }
        }
    }

    // CREATE: saves a prescription and all its items.
    // It uses the connection passed in, so DispensingService can save the
    // stock changes and the prescription together (commit or rollback).
    public void insert(Connection conn, Prescription p) throws SQLException {
        String sql = "INSERT INTO prescription (customer_id, pharmacist_id, date_issued, doctor_name) VALUES (?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getCustomer().getId());
            ps.setInt(2, p.getPharmacist().getId());
            ps.setTimestamp(3, Timestamp.valueOf(p.getDateIssued()));
            ps.setString(4, p.getDoctorName());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setId(keys.getInt(1));
                }
            }
        }

        String itemSql = "INSERT INTO prescription_item (prescription_id, medicine_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(itemSql)) {
            for (PrescriptionItem item : p.getItems()) {
                ps.setInt(1, p.getId());
                ps.setInt(2, item.getMedicine().getId());
                ps.setInt(3, item.getQuantity());
                ps.setDouble(4, item.getUnitPrice());
                ps.executeUpdate();
            }
        }
    }

    // Normal insert: opens its own connection
    public void insert(Prescription p) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            insert(conn, p);
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM prescription WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
