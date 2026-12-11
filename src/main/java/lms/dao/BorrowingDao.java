package lms.dao;

import lms.model.Borrowing;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class BorrowingDao {

    private static final String SELECT_BASE =
            "SELECT br.borrowing_id, br.book_id, bk.title, bk.isbn, br.student_id, "
          + "       st.full_name AS student_name, st.faculty_code, us.full_name AS staff_name, "
          + "       br.borrow_date, br.due_date, br.return_date, br.status, "
          + "       CAST(julianday(date('now')) - julianday(br.due_date) AS INTEGER) AS days_overdue "
          + "FROM Borrowings br "
          + "JOIN Books    bk ON bk.book_id    = br.book_id "
          + "JOIN Students st ON st.student_id = br.student_id "
          + "JOIN Users    us ON us.user_id    = br.processed_by ";

    public static List<Borrowing> findOpen(Connection c) throws SQLException {
        return run(c, SELECT_BASE + "WHERE br.return_date IS NULL ORDER BY br.due_date");
    }

    public static List<Borrowing> findOverdue(Connection c) throws SQLException {
        return run(c, SELECT_BASE + "WHERE br.return_date IS NULL AND br.due_date < date('now') "
                                  + "ORDER BY br.due_date");
    }

    public static List<Borrowing> findRecent(Connection c, int limit) throws SQLException {
        return run(c, SELECT_BASE + "ORDER BY br.borrow_date DESC, br.borrowing_id DESC LIMIT " + limit);
    }

    public static List<Borrowing> findByStudent(Connection c, int studentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                SELECT_BASE + "WHERE br.student_id = ? ORDER BY br.borrowing_id DESC")) {
            ps.setInt(1, studentId);
            return run(ps);
        }
    }

    public static Borrowing findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE br.borrowing_id = ?")) {
            ps.setInt(1, id);
            List<Borrowing> rows = run(ps);
            return rows.isEmpty() ? null : rows.get(0);
        }
    }

    public static int insert(Connection c, int bookId, int studentId, int staffId,
                             String borrowDate, String dueDate) throws SQLException {
        String sql = "INSERT INTO Borrowings (book_id, student_id, processed_by, borrow_date, due_date, "
                   + "                        return_date, status) VALUES (?,?,?,?,?,NULL,'Borrowed')";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, bookId);
            ps.setInt(2, studentId);
            ps.setInt(3, staffId);
            ps.setString(4, borrowDate);
            ps.setString(5, dueDate);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public static void markReturned(Connection c, int borrowingId, String returnDate) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE Borrowings SET return_date = ?, status = 'Returned' "
              + "WHERE borrowing_id = ? AND return_date IS NULL")) {
            ps.setString(1, returnDate);
            ps.setInt(2, borrowingId);
            ps.executeUpdate();
        }
    }

    /**
     * Applies the overdue rule to every open loan.
     * A loan is overdue when the book has not come back and the due date is
     * earlier than today; a loan that is due today is not late yet.
     */
    public static int refreshOverdue(Connection c) throws SQLException {
        String sql = "UPDATE Borrowings SET status = 'Overdue' "
                   + "WHERE return_date IS NULL AND status = 'Borrowed' AND due_date < date('now')";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    public static int openLoanCount(Connection c, int studentId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM Borrowings WHERE student_id = ? AND return_date IS NULL", studentId);
    }

    public static int openLoanCountForBook(Connection c, int bookId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM Borrowings WHERE book_id = ? AND return_date IS NULL", bookId);
    }

    public static boolean hasOverdue(Connection c, int studentId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM Borrowings WHERE student_id = ? AND return_date IS NULL "
                      + "AND due_date < date('now')", studentId) > 0;
    }

    public static boolean hasOpenLoanForBook(Connection c, int studentId, int bookId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM Borrowings WHERE student_id = ? AND book_id = ? AND return_date IS NULL")) {
            ps.setInt(1, studentId);
            ps.setInt(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static int count(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static List<Borrowing> run(Connection c, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            return run(ps);
        }
    }

    private static List<Borrowing> run(PreparedStatement ps) throws SQLException {
        List<Borrowing> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Borrowing b = new Borrowing();
                b.id = rs.getInt("borrowing_id");
                b.bookId = rs.getInt("book_id");
                b.bookTitle = rs.getString("title");
                b.isbn = rs.getString("isbn");
                b.studentId = rs.getInt("student_id");
                b.studentName = rs.getString("student_name");
                b.facultyCode = rs.getString("faculty_code");
                b.processedBy = rs.getString("staff_name");
                b.borrowDate = rs.getString("borrow_date");
                b.dueDate = rs.getString("due_date");
                b.returnDate = rs.getString("return_date");
                b.status = rs.getString("status");
                b.daysOverdue = rs.getInt("days_overdue");
                list.add(b);
            }
        }
        return list;
    }

/** Every loan this student has ever taken, open or returned. */
    public static int loanHistoryCountForStudent(Connection c, int studentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM Borrowings WHERE student_id = ?")) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Every loan this member of staff recorded at the desk. */
    public static int loanCountForStaff(Connection c, int userId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM Borrowings WHERE processed_by = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
