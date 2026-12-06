package pharmacy.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pharmacy.model.Pharmacist;

public class PharmacistDAO {

    public PharmacistDAO() {
    }

    private Pharmacist readRow(ResultSet rs) throws SQLException {
        return new Pharmacist(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("phone"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("role"));
    }

    public List<Pharmacist> findAll() throws SQLException {
        List<Pharmacist> list = new ArrayList<Pharmacist>();
        String sql = "SELECT id, name, phone, username, password_hash, role FROM pharmacist ORDER BY id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(readRow(rs));
            }
        }
        return list;
    }

    // used by the login screen. Returns null if the username does not exist.
    public Pharmacist findByUsername(String username) throws SQLException {
        String sql = "SELECT id, name, phone, username, password_hash, role FROM pharmacist WHERE username = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readRow(rs);
                }
            }
        }
        return null;
    }

    public void insert(Pharmacist p) throws SQLException {
        String sql = "INSERT INTO pharmacist (name, phone, username, password_hash, role) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getName());
            ps.setString(2, p.getPhone());
            ps.setString(3, p.getUsername());
            ps.setString(4, p.getPasswordHash());
            ps.setString(5, p.getRole());
            ps.executeUpdate();
        }
    }

    public void update(Pharmacist p) throws SQLException {
        String sql = "UPDATE pharmacist SET name = ?, phone = ?, username = ?, password_hash = ?, role = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p.getName());
            ps.setString(2, p.getPhone());
            ps.setString(3, p.getUsername());
            ps.setString(4, p.getPasswordHash());
            ps.setString(5, p.getRole());
            ps.setInt(6, p.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM pharmacist WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
