package pharmacy.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A simple record of what users did (login, add, update, delete, payment). */
public class ActivityLogDAO {

    /** Saves one line. If saving fails the program carries on: a log must never stop real work. */
    public static void log(String username, String action, String details) {
        String sql = "INSERT INTO activity_log (username, action, details, created_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username == null ? "?" : username);
            ps.setString(2, action);
            ps.setString(3, details.length() > 200 ? details.substring(0, 200) : details);
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        } catch (Exception e) {
            // ignore
        }
    }

    // READ: the newest lines first. Each row is {time, user, action, details}
    public List<String[]> findRecent(int limit) throws SQLException {
        List<String[]> list = new ArrayList<String[]>();
        String sql = "SELECT username, action, details, created_at FROM activity_log "
                + "ORDER BY created_at DESC, id DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String time = rs.getTimestamp("created_at").toLocalDateTime()
                            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    list.add(new String[] {time, rs.getString("username"),
                            rs.getString("action"), rs.getString("details")});
                }
            }
        }
        return list;
    }
}
