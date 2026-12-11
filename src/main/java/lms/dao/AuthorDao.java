package lms.dao;

import lms.model.Author;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AuthorDao {

    public static List<Author> findAll(Connection c) throws SQLException {
        String sql = "SELECT a.author_id, a.author_name, a.nationality, "
                   + "       (SELECT COUNT(*) FROM Books b WHERE b.author_id = a.author_id) AS books "
                   + "FROM Authors a ORDER BY a.author_name";
        List<Author> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Author author = new Author(rs.getInt("author_id"), rs.getString("author_name"),
                                           rs.getString("nationality"));
                author.bookCount = rs.getInt("books");
                list.add(author);
            }
        }
        return list;
    }

    public static int insert(Connection c, String name, String nationality) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Authors (author_name, nationality) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, nationality);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public static void update(Connection c, int id, String name, String nationality) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE Authors SET author_name = ?, nationality = ? WHERE author_id = ?")) {
            ps.setString(1, name);
            ps.setString(2, nationality);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public static void delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM Authors WHERE author_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
