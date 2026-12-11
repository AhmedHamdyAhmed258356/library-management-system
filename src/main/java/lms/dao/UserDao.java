package lms.dao;

import lms.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    public static User findByUsername(Connection c, String username) throws SQLException {
        String sql = "SELECT user_id, username, full_name, role, is_active, created_on "
                   + "FROM Users WHERE username = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Reads the stored hash only. It is used by AuthService and never sent to the screen. */
    public static String findHash(Connection c, String username) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM Users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public static List<User> findAll(Connection c) throws SQLException {
        List<User> list = new ArrayList<>();
        String sql = "SELECT user_id, username, full_name, role, is_active, created_on "
                   + "FROM Users ORDER BY role, full_name";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public static int insert(Connection c, User u, String passwordHash) throws SQLException {
        String sql = "INSERT INTO Users (username, password_hash, full_name, role, is_active) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.username);
            ps.setString(2, passwordHash);
            ps.setString(3, u.fullName);
            ps.setString(4, u.role);
            ps.setInt(5, u.active ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public static void setActive(Connection c, int id, boolean active) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE Users SET is_active = ? WHERE user_id = ?")) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public static void updatePassword(Connection c, int id, String passwordHash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE Users SET password_hash = ? WHERE user_id = ?")) {
            ps.setString(1, passwordHash);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public static int countAdministrators(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM Users WHERE role = 'Administrator' AND is_active = 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getInt("user_id");
        u.username = rs.getString("username");
        u.fullName = rs.getString("full_name");
        u.role = rs.getString("role");
        u.active = rs.getInt("is_active") == 1;
        u.createdOn = rs.getString("created_on");
        return u;
    }

public static void delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM Users WHERE user_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public static void updateProfile(Connection c, int id, String fullName, String role) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE Users SET full_name = ?, role = ? WHERE user_id = ?")) {
            ps.setString(1, fullName);
            ps.setString(2, role);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }
}
