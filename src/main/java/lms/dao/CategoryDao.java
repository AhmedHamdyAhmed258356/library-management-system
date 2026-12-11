package lms.dao;

import lms.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Data access for Categories. Every statement is prepared, never built by string concatenation. */
public class CategoryDao {

    public static List<Category> findAll(Connection c) throws SQLException {
        String sql = "SELECT c.category_id, c.category_name, "
                   + "       (SELECT COUNT(*) FROM Books b WHERE b.category_id = c.category_id) AS books "
                   + "FROM Categories c ORDER BY c.category_name";
        List<Category> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Category category = new Category(rs.getInt("category_id"), rs.getString("category_name"));
                category.bookCount = rs.getInt("books");
                list.add(category);
            }
        }
        return list;
    }

    public static int insert(Connection c, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Categories (category_name) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public static void rename(Connection c, int id, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE Categories SET category_name = ? WHERE category_id = ?")) {
            ps.setString(1, name);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public static void delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM Categories WHERE category_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
