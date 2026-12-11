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
        String sql = "SELECT id, name, phone, username, password_hash, role FROM pharmacist WHERE active = 1 ORDER BY id";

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
        String sql = "SELECT id, name, phone, username, password_hash, role FROM pharmacist WHERE username = ? AND active = 1";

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

    // DELETE (soft delete): the account can no longer log in, but old prescriptions still show the name
    public void delete(int id) throws SQLException {
        String sql = "UPDATE pharmacist SET active = 0 WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // Changes only the password of one account
    public void updatePassword(int id, String passwordHash) throws SQLException {
        String sql = "UPDATE pharmacist SET password_hash = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, passwordHash);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    // True if another account (also a deleted one) already has this username
    public boolean isUsernameTaken(String username, int exceptId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM pharmacist WHERE LOWER(username) = LOWER(?) AND id <> ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setInt(2, exceptId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
