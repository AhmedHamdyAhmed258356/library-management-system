package lms.dao;

import lms.model.Book;
import lms.model.CopyAudit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class BookDao {

    private static final String SELECT_BASE =
            "SELECT bk.book_id, bk.isbn, bk.title, bk.publication_year, bk.total_copies, "
          + "       bk.available_copies, bk.category_id, bk.author_id, "
          + "       c.category_name, a.author_name "
          + "FROM Books bk "
          + "JOIN Categories c ON c.category_id = bk.category_id "
          + "JOIN Authors a    ON a.author_id   = bk.author_id ";

    public static List<Book> search(Connection c, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE);
        boolean filtered = keyword != null && !keyword.trim().isEmpty();
        if (filtered) {
            sql.append("WHERE bk.title LIKE ? OR bk.isbn LIKE ? OR a.author_name LIKE ? OR c.category_name LIKE ? ");
        }
        sql.append("ORDER BY bk.title");
        List<Book> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            if (filtered) {
                String like = "%" + keyword.trim() + "%";
                for (int i = 1; i <= 4; i++) {
                    ps.setString(i, like);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public static Book findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE bk.book_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public static int insert(Connection c, Book b) throws SQLException {
        String sql = "INSERT INTO Books (isbn, title, publication_year, total_copies, available_copies, "
                   + "                   category_id, author_id) VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, b.isbn);
            ps.setString(2, b.title);
            if (b.publicationYear == null) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, b.publicationYear);
            }
            ps.setInt(4, b.totalCopies);
            ps.setInt(5, b.availableCopies);
            ps.setInt(6, b.categoryId);
            ps.setInt(7, b.authorId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public static void update(Connection c, Book b) throws SQLException {
        String sql = "UPDATE Books SET isbn = ?, title = ?, publication_year = ?, category_id = ?, author_id = ? "
                   + "WHERE book_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, b.isbn);
            ps.setString(2, b.title);
            if (b.publicationYear == null) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, b.publicationYear);
            }
            ps.setInt(4, b.categoryId);
            ps.setInt(5, b.authorId);
            ps.setInt(6, b.id);
            ps.executeUpdate();
        }
    }

    /** Moves available_copies by delta (+1 on return, -1 on loan). */
    public static void adjustAvailable(Connection c, int bookId, int delta) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE Books SET available_copies = available_copies + ? WHERE book_id = ?")) {
            ps.setInt(1, delta);
            ps.setInt(2, bookId);
            ps.executeUpdate();
        }
    }

    /** Changes the number of copies owned without breaking the copy rule for open loans. */
    public static void setTotalCopies(Connection c, int bookId, int newTotal) throws SQLException {
        String sql = "UPDATE Books SET total_copies = ?, available_copies = available_copies + (? - total_copies) "
                   + "WHERE book_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, newTotal);
            ps.setInt(2, newTotal);
            ps.setInt(3, bookId);
            ps.executeUpdate();
        }
    }

    public static void delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM Books WHERE book_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public static List<CopyAudit> audit(Connection c) throws SQLException {
        List<CopyAudit> list = new ArrayList<>();
        String sql = "SELECT book_id, title, total_copies, available_copies, open_loans, expected_available "
                   + "FROM v_copy_audit ORDER BY title";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CopyAudit row = new CopyAudit();
                row.bookId = rs.getInt("book_id");
                row.title = rs.getString("title");
                row.totalCopies = rs.getInt("total_copies");
                row.availableCopies = rs.getInt("available_copies");
                row.openLoans = rs.getInt("open_loans");
                row.expectedAvailable = rs.getInt("expected_available");
                list.add(row);
            }
        }
        return list;
    }

    private static Book map(ResultSet rs) throws SQLException {
        Book b = new Book();
        b.id = rs.getInt("book_id");
        b.isbn = rs.getString("isbn");
        b.title = rs.getString("title");
        int year = rs.getInt("publication_year");
        b.publicationYear = rs.wasNull() ? null : year;
        b.totalCopies = rs.getInt("total_copies");
        b.availableCopies = rs.getInt("available_copies");
        b.categoryId = rs.getInt("category_id");
        b.authorId = rs.getInt("author_id");
        b.categoryName = rs.getString("category_name");
        b.authorName = rs.getString("author_name");
        return b;
    }

/** How many titles name this author. Used before an author is deleted. */
    public static int countByAuthor(Connection c, int authorId) throws SQLException {
        return count(c, "SELECT count(*) FROM Books WHERE author_id = ?", authorId);
    }

    /** How many titles sit in this category. Used before a category is deleted. */
    public static int countByCategory(Connection c, int categoryId) throws SQLException {
        return count(c, "SELECT count(*) FROM Books WHERE category_id = ?", categoryId);
    }

    /** Every loan this title has ever been part of, open or returned. */
    public static int loanHistoryCount(Connection c, int bookId) throws SQLException {
        return count(c, "SELECT count(*) FROM Borrowings WHERE book_id = ?", bookId);
    }

    private static int count(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
