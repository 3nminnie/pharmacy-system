package pharmacy.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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

    // READ: medicines that are still in use (deleted ones are hidden but kept for old bills)
    public List<Medicine> findAll() throws SQLException {
        List<Medicine> list = new ArrayList<Medicine>();
        String sql = "SELECT id, name, price, quantity, expiry_date, type, extra_value "
                + "FROM medicine WHERE active = 1 ORDER BY id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(readRow(rs));
            }
        }
        return list;
    }

    // CREATE: saves a new medicine and gives the object the id made by the database
    public void insert(Connection conn, Medicine m) throws SQLException {
        String sql = "INSERT INTO medicine (name, price, quantity, expiry_date, type, extra_value) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.getName());
            ps.setDouble(2, m.getPrice());
            ps.setInt(3, m.getQuantity());
            ps.setDate(4, Date.valueOf(m.getExpiryDate()));
            ps.setString(5, m.getType());
            ps.setDouble(6, m.getExtraValue());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    m.setId(keys.getInt(1));
                }
            }
        }
    }

    public void insert(Medicine m) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            insert(conn, m);
        }
    }

    // UPDATE: changes the details of a medicine (name, price, expiry, type, extra value).
    // The quantity is NOT changed here. Stock only changes through reduceStock / addStock,
    // so every change is recorded and two users cannot overwrite each other's stock.
    public void update(Medicine m) throws SQLException {
        String sql = "UPDATE medicine SET name = ?, price = ?, expiry_date = ?, "
                + "type = ?, extra_value = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getName());
            ps.setDouble(2, m.getPrice());
            ps.setDate(3, Date.valueOf(m.getExpiryDate()));
            ps.setString(4, m.getType());
            ps.setDouble(5, m.getExtraValue());
            ps.setInt(6, m.getId());
            ps.executeUpdate();
        }
    }

    /**
     * Takes stock away, but only if there is enough. The check and the change happen in
     * one SQL statement, so two cashiers can never sell the same last units.
     * @return false if there was not enough stock (nothing is changed then)
     */
    public boolean reduceStock(Connection conn, int medicineId, int amount) throws SQLException {
        String sql = "UPDATE medicine SET quantity = quantity - ? WHERE id = ? AND quantity >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, amount);
            ps.setInt(2, medicineId);
            ps.setInt(3, amount);
            return ps.executeUpdate() == 1;
        }
    }

    /** Adds stock (for example when a delivery arrives). */
    public void addStock(Connection conn, int medicineId, int amount) throws SQLException {
        String sql = "UPDATE medicine SET quantity = quantity + ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, amount);
            ps.setInt(2, medicineId);
            ps.executeUpdate();
        }
    }

    /** The stock in the database right now (-1 if the medicine does not exist). */
    public int currentStock(Connection conn, int medicineId) throws SQLException {
        String sql = "SELECT quantity FROM medicine WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, medicineId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    // DELETE (soft delete): the medicine is hidden, but old prescriptions and bills still show it
    public void delete(int id) throws SQLException {
        String sql = "UPDATE medicine SET active = 0 WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
