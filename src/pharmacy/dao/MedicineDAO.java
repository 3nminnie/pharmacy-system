package pharmacy.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import pharmacy.model.Injection;
import pharmacy.model.Medicine;
import pharmacy.model.Syrup;
import pharmacy.model.Tablet;

public class MedicineDAO {

    public MedicineDAO() {
    }

    // Turns one database row into the right kind of Medicine object.
    // The "type" column decides if it becomes a Tablet, Syrup or Injection.
    static Medicine readRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String name = rs.getString("name");
        double price = rs.getDouble("price");
        int quantity = rs.getInt("quantity");
        LocalDate expiry = rs.getDate("expiry_date").toLocalDate();
        String type = rs.getString("type");
        double extra = rs.getDouble("extra_value");

        if ("SYRUP".equalsIgnoreCase(type)) {
            return new Syrup(id, name, price, quantity, expiry, extra);
        }
        if ("INJECTION".equalsIgnoreCase(type)) {
            return new Injection(id, name, price, quantity, expiry, extra);
        }
        return new Tablet(id, name, price, quantity, expiry, extra);
    }

    public List<Medicine> findAll() throws SQLException {
        List<Medicine> list = new ArrayList<Medicine>();
        String sql = "SELECT id, name, price, quantity, expiry_date, type, extra_value "
                + "FROM medicine ORDER BY id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(readRow(rs));
            }
        }
        return list;
    }

    public void insert(Medicine m) throws SQLException {
        String sql = "INSERT INTO medicine (name, price, quantity, expiry_date, type, extra_value) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, m.getName());
            ps.setDouble(2, m.getPrice());
            ps.setInt(3, m.getQuantity());
            ps.setDate(4, Date.valueOf(m.getExpiryDate()));
            ps.setString(5, m.getType());
            ps.setDouble(6, m.getExtraValue());
            ps.executeUpdate();
        }
    }

    // Normal update: opens its own connection
    public void update(Medicine m) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            update(conn, m);
        }
    }

    // Update using a connection that is passed in. DispensingService uses this
    // so that several updates can be saved together in one transaction.
    public void update(Connection conn, Medicine m) throws SQLException {
        String sql = "UPDATE medicine SET name = ?, price = ?, quantity = ?, expiry_date = ?, "
                + "type = ?, extra_value = ? WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getName());
            ps.setDouble(2, m.getPrice());
            ps.setInt(3, m.getQuantity());
            ps.setDate(4, Date.valueOf(m.getExpiryDate()));
            ps.setString(5, m.getType());
            ps.setDouble(6, m.getExtraValue());
            ps.setInt(7, m.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM medicine WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
