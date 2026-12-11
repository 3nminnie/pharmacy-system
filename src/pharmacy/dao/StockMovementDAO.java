package pharmacy.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import pharmacy.model.StockMovement;

/** Saves and loads the stock history (the stock_movement table). */
public class StockMovementDAO {

    // CREATE: uses the connection passed in, so it is saved in the same transaction as the stock change
    public void insert(Connection conn, StockMovement m) throws SQLException {
        String sql = "INSERT INTO stock_movement (medicine_id, type, quantity_change, supplier_id, "
                + "reference, username, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, m.getMedicineId());
            ps.setString(2, m.getType());
            ps.setInt(3, m.getQuantityChange());
            if (m.getSupplierId() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, m.getSupplierId());
            }
            ps.setString(5, m.getReference());
            ps.setString(6, m.getUsername());
            ps.setTimestamp(7, Timestamp.valueOf(m.getCreatedAt()));
            ps.executeUpdate();
        }
    }

    // READ: the newest movements first
    public List<StockMovement> findRecent(int limit) throws SQLException {
        List<StockMovement> list = new ArrayList<StockMovement>();
        String sql = "SELECT sm.*, m.name AS medicine_name, s.name AS supplier_name "
                + "FROM stock_movement sm "
                + "JOIN medicine m ON sm.medicine_id = m.id "
                + "LEFT JOIN supplier s ON sm.supplier_id = s.id "
                + "ORDER BY sm.created_at DESC, sm.id DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int supplierId = rs.getInt("supplier_id");
                    Integer supplier = rs.wasNull() ? null : supplierId;
                    StockMovement m = new StockMovement(rs.getInt("medicine_id"), rs.getString("type"),
                            rs.getInt("quantity_change"), supplier,
                            rs.getString("reference"), rs.getString("username"));
                    m.setId(rs.getInt("id"));
                    m.setMedicineName(rs.getString("medicine_name"));
                    m.setSupplierName(rs.getString("supplier_name"));
                    m.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    list.add(m);
                }
            }
        }
        return list;
    }
}
