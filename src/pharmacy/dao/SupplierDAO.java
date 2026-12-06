package pharmacy.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pharmacy.model.Supplier;

public class SupplierDAO {

    public SupplierDAO() {
    }

    // READ: get all suppliers
    public List<Supplier> findAll() throws SQLException {
        List<Supplier> list = new ArrayList<Supplier>();
        String sql = "SELECT id, name, phone, email, address FROM supplier ORDER BY id";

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

    // DELETE: remove a supplier
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM supplier WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}