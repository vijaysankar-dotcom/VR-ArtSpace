package vrartspace.database;

import vrartspace.security.PasswordManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

/**
 * Data Access Object for administrator authentication and first-run account setup.
 */
public class AdminDAO {

    public boolean hasAnyAdmin() {
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM admin_users")) {
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public void createAdmin(String username, String rawPassword) throws SQLException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        String hash = PasswordManager.hashPassword(rawPassword);
        String sql = "INSERT INTO admin_users (username, password_hash, created_at) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, hash);
            ps.setString(3, LocalDateTime.now().toString());
            ps.executeUpdate();
        }
    }

    public boolean authenticate(String username, String rawPassword) {
        if (username == null || rawPassword == null) {
            return false;
        }
        String sql = "SELECT password_hash FROM admin_users WHERE username = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return PasswordManager.verifyPassword(rawPassword, rs.getString("password_hash"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Admin authentication error: " + e.getMessage());
        }
        return false;
    }
}
