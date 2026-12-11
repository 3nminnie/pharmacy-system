package pharmacy.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pharmacy.model.Medicine;
import pharmacy.model.Supplier;

public class SupplierDAO {

    public SupplierDAO() {
    }

    // READ: get all suppliers
    public List<Supplier> findAll() throws SQLException {
        List<Supplier> list = new ArrayList<Supplier>();
        String sql = "SELECT id, name, phone, email, address FROM supplier WHERE active = 1 ORDER BY id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Supplier s = new Supplier(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"));
                list.add(s);
            }
        }
        return list;
    }

    // CREATE: add a new supplier
    public void insert(Supplier s) throws SQLException {
        String sql = "INSERT INTO supplier (name, phone, email, address) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, s.getName());
            ps.setString(2, s.getPhone());
            ps.setString(3, s.getEmail());
            ps.setString(4, s.getAddress());
            ps.executeUpdate();
        }
    }

    // UPDATE: change an existing supplier
    public void update(Supplier s) throws SQLException {
        String sql = "UPDATE supplier SET name = ?, phone = ?, email = ?, address = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, s.getName());
            ps.setString(2, s.getPhone());
            ps.setString(3, s.getEmail());
            ps.setString(4, s.getAddress());
            ps.setInt(5, s.getId());
            ps.executeUpdate();
        }
    }

    // READ: the medicines that one supplier provides (supplier_medicine table)
    public List<Medicine> findMedicines(int supplierId) throws SQLException {
        List<Medicine> list = new ArrayList<Medicine>();
        String sql = "SELECT m.id, m.name, m.price, m.quantity, m.expiry_date, m.type, m.extra_value "
                + "FROM supplier_medicine sm "
                + "JOIN medicine m ON sm.medicine_id = m.id "
                + "WHERE sm.supplier_id = ? AND m.active = 1 ORDER BY m.name";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(MedicineDAO.readRow(rs));
                }
            }
        }
        return list;
    }

    // CREATE: say that this supplier provides this medicine.
    // INSERT IGNORE means adding the same pair twice does nothing.
    public void addMedicine(int supplierId, int medicineId) throws SQLException {
        String sql = "INSERT IGNORE INTO supplier_medicine (supplier_id, medicine_id) VALUES (?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, supplierId);
            ps.setInt(2, medicineId);
            ps.executeUpdate();
        }
    }

    // DELETE: this supplier no longer provides this medicine
    public void removeMedicine(int supplierId, int medicineId) throws SQLException {
        String sql = "DELETE FROM supplier_medicine WHERE supplier_id = ? AND medicine_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, supplierId);
            ps.setInt(2, medicineId);
            ps.executeUpdate();
        }
    }

    // DELETE (soft delete): the supplier is hidden, but the stock history that names it stays
    public void delete(int id) throws SQLException {
        String sql = "UPDATE supplier SET active = 0 WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // READ: for every medicine id, the names of the suppliers that supply it (for the Medicine screen)
    public java.util.Map<Integer, String> findSupplierNamesByMedicine() throws SQLException {
        java.util.Map<Integer, String> map = new java.util.HashMap<Integer, String>();
        String sql = "SELECT sm.medicine_id, s.name FROM supplier_medicine sm "
                + "JOIN supplier s ON sm.supplier_id = s.id WHERE s.active = 1 ORDER BY s.name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("medicine_id");
                String old = map.get(id);
                map.put(id, old == null ? rs.getString("name") : old + ", " + rs.getString("name"));
            }
        }
        return map;
    }

    // READ: how many medicines each supplier supplies (supplier id -> count)
    public java.util.Map<Integer, Integer> countMedicinesBySupplier() throws SQLException {
        java.util.Map<Integer, Integer> map = new java.util.HashMap<Integer, Integer>();
        String sql = "SELECT sm.supplier_id, COUNT(*) AS total FROM supplier_medicine sm "
                + "JOIN medicine m ON sm.medicine_id = m.id WHERE m.active = 1 GROUP BY sm.supplier_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt("supplier_id"), rs.getInt("total"));
            }
        }
        return map;
    }
}
